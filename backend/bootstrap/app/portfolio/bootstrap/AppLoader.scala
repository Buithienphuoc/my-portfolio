package portfolio.bootstrap

import java.time.Duration
import java.util.concurrent.Executors

import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

import play.api.*
import play.api.ApplicationLoader.Context
import play.api.mvc.EssentialFilter
import play.api.routing.Router
import play.filters.HttpFiltersComponents
import play.filters.cors.CORSComponents
import play.filters.gzip.GzipFilterComponents
import router.Routes

import portfolio.chatbot.adapter.http.ChatController
import portfolio.chatbot.adapter.langchain.{OllamaEmbedder, OllamaLanguageModel}
import portfolio.chatbot.adapter.persistence.{PgChatHistory, PgKnowledgeStore}
import portfolio.chatbot.application.*
import portfolio.chatbot.application.graph.AssistantGraph
import portfolio.hobby.adapter.http.HobbyController
import portfolio.hobby.adapter.persistence.PgHobbyRepository
import portfolio.hobby.application.HobbyService
import portfolio.mailbox.adapter.http.MailboxController
import portfolio.mailbox.adapter.persistence.PgMessageRepository
import portfolio.mailbox.application.MailboxService
import portfolio.media.adapter.http.MediaController
import portfolio.media.adapter.persistence.PgMediaRepository
import portfolio.media.application.MediaService
import portfolio.page.adapter.http.PageController
import portfolio.page.adapter.persistence.PgPageRepository
import portfolio.page.application.PageService
import portfolio.platform.{AdminAuth, Db, Migrations, RateLimiter}
import portfolio.post.adapter.http.PostController
import portfolio.post.adapter.persistence.PgPostRepository
import portfolio.post.application.PostService
import portfolio.profile.adapter.http.ProfileController
import portfolio.profile.adapter.persistence.PgProfileRepository
import portfolio.profile.application.ProfileService
import portfolio.projects.adapter.http.ProjectController
import portfolio.projects.adapter.persistence.PgProjectRepository
import portfolio.projects.application.ProjectService

/** Play entry point (play.application.loader): compile-time wiring, no runtime DI container. */
final class AppLoader extends ApplicationLoader:
  def load(context: Context): Application =
    LoggerConfigurator(context.environment.classLoader).foreach(_.configure(context.environment, context.initialConfiguration, Map.empty))
    AppComponents(context).application

/**
 * Composition root: the only place that knows which adapter implements which port.
 * Modules never import each other; they meet here.
 */
final class AppComponents(context: Context)
    extends BuiltInComponentsFromContext(context), HttpFiltersComponents, CORSComponents, GzipFilterComponents:

  private val log = Logger("portfolio")
  private val cfg = configuration.get[Configuration]("portfolio")

  // ---- infrastructure ------------------------------------------------------------------------
  val db: Db = Db(cfg.get[String]("db.url"), cfg.getOptional[String]("db.user").filter(_.nonEmpty),
    cfg.getOptional[String]("db.password").filter(_.nonEmpty), cfg.get[Int]("db.pool-size"))
  applicationLifecycle.addStopHook(() => Future.successful(db.close()))
  log.info(s"Flyway: ${Migrations.run(db.dataSource)} migration(s) applied")

  private val blockingPool = Executors.newVirtualThreadPerTaskExecutor()
  applicationLifecycle.addStopHook(() => Future.successful(blockingPool.shutdown()))
  val blocking: ExecutionContext = ExecutionContext.fromExecutor(blockingPool)

  val admin = AdminAuth(cfg.getOptional[String]("admin-token").filter(_.nonEmpty), playBodyParsers)(using executionContext)

  // ---- domain modules ------------------------------------------------------------------------
  val media    = MediaService(PgMediaRepository(db))
  val profile  = ProfileService(PgProfileRepository(db))
  val pages    = PageService(PgPageRepository(db))
  val projects = ProjectService(PgProjectRepository(db))
  val hobbies  = HobbyService(PgHobbyRepository(db))
  val mailbox  = MailboxService(PgMessageRepository(db), cfg.get[Int]("mailbox.max-per-hour"))
  private val postService = PostService(PgPostRepository(db))

  Seeder.seedMedia(media, environment, log)

  // ---- chatbot module ------------------------------------------------------------------------
  private val ollamaUrl = cfg.get[String]("ollama.base-url")
  val llm: LanguageModel = OllamaLanguageModel(ollamaUrl, cfg.get[String]("ollama.chat-model"),
    cfg.get[Double]("ollama.temperature"), Duration.ofSeconds(cfg.get[Int]("ollama.timeout-seconds").toLong))
  val embedder: Option[EmbeddingModel] = cfg.getOptional[String]("ollama.embedding-model").filter(_.nonEmpty)
    .map(m => OllamaEmbedder(ollamaUrl, m, Duration.ofSeconds(60)))

  private val knowledgeStore = PgKnowledgeStore(db)
  private val knowledgeSource = SiteKnowledgeSource(profile, pages, projects, postService, hobbies)
  private val retriever = Retriever(knowledgeStore, embedder)
  private val ownerName = () => profile.resume().toOption.map(_.profile.fullName).getOrElse("the site owner")
  val assistant = AssistantService(AssistantGraph(llm, retriever, ownerName), PgChatHistory(db),
    KnowledgeIndexer(knowledgeSource, knowledgeStore, embedder), retriever, knowledgeStore, llm, embedder)

  /** Re-index in the background so a slow or missing Ollama never delays start-up. */
  def reindexInBackground(reason: String): Unit =
    Future {
      try
        val r = assistant.reindex()
        log.info(s"Knowledge base re-indexed ($reason): ${r.documents} documents, ${r.chunks} chunks, ${r.embedded} embedded" +
          r.error.fold("")(e => s"; embedding error: $e"))
      catch case NonFatal(e) => log.warn(s"Knowledge re-index failed ($reason): ${e.getMessage}")
    }(using blocking)

  // Posts change the knowledge base: decorate the post use cases so every edit triggers a re-index.
  val posts = ReindexingPostUseCases(postService, () => reindexInBackground("post changed"))

  reindexInBackground("start-up")

  // Ollama may still be downloading the embedding model at start-up. Every two minutes, retry the
  // embeddings that are missing (unchanged chunks reuse their stored vectors, so this is cheap).
  private val retryScheduler = Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().name("knowledge-retry").factory())
  applicationLifecycle.addStopHook(() => Future.successful(retryScheduler.shutdownNow()))
  if embedder.isDefined then
    retryScheduler.scheduleWithFixedDelay(() => {
      val s = assistant.status()
      if s.chunks > 0 && s.embeddedChunks < s.chunks then reindexInBackground("missing embeddings")
    }, 2, 2, java.util.concurrent.TimeUnit.MINUTES)

  // ---- HTTP ----------------------------------------------------------------------------------
  private val chatLimiter = RateLimiter(cfg.get[Int]("chat.max-per-window"), cfg.get[Int]("chat.window-seconds"))

  lazy val router: Router = Routes(
    httpErrorHandler,
    HealthController(controllerComponents, db),
    PageController(controllerComponents, pages, admin),
    ProfileController(controllerComponents, profile),
    ProjectController(controllerComponents, projects),
    PostController(controllerComponents, posts, admin),
    MailboxController(controllerComponents, mailbox, admin),
    HobbyController(controllerComponents, hobbies),
    MediaController(controllerComponents, media, admin),
    ChatController(controllerComponents, assistant, assistant, admin, chatLimiter, blocking)
  )

  // A JSON API authenticated by bearer token, without cookies: the CSRF filter is left out on purpose.
  override def httpFilters: Seq[EssentialFilter] = Seq(corsFilter, gzipFilter, securityHeadersFilter, allowedHostsFilter)

package portfolio.chatbot.application

import java.util.UUID

import scala.util.control.NonFatal

import portfolio.chatbot.application.graph.AssistantGraph
import portfolio.chatbot.domain.*
import portfolio.core.*

/** Application service behind the inbound ports: persists the conversation and runs the graph. */
final class AssistantService(
  graph: AssistantGraph,
  history: ChatHistory,
  indexer: KnowledgeIndexer,
  retriever: Retriever,
  store: KnowledgeStore,
  llm: LanguageModel,
  embedder: Option[EmbeddingModel]
) extends AskAssistant, ManageKnowledge:

  def ask(sessionId: Option[UUID], question: String, clientIpHash: String): Result[ChatAnswer] =
    val id = sessionId.getOrElse(UUID.randomUUID())
    val started = System.nanoTime()
    try
      history.ensureSession(id, clientIpHash)
      val past = history.recent(id, 10)
      val state = graph.run(question, past)
      val sources = state.chunks.filter(_.chunk.sourceType != "profile").map(c => SourceRef(c.chunk.title, c.chunk.url, c.chunk.sourceType))
        .distinct.take(4)
      val latency = (System.nanoTime() - started) / 1_000_000
      if !state.blocked then
        history.append(id, ChatRole.USER, question.trim.take(1000), Nil, Nil, None)
        history.append(id, ChatRole.ASSISTANT, state.reply, sources, state.trace, Some(latency))
      Right(ChatAnswer(id, state.reply, if state.intent == "smalltalk" then Nil else sources, state.trace, state.modelUsed, latency))
    catch case NonFatal(e) => Left(DomainError.Unavailable(s"The assistant failed: ${e.getMessage}"))

  def history(sessionId: UUID): List[ChatTurn] = history.recent(sessionId, 50)

  def reindex(): IndexReport =
    val report = indexer.reindex()
    retriever.refresh()
    report

  def status(): KnowledgeStatus =
    val (chunks, embedded) = store.counts()
    KnowledgeStatus(chunks, embedded, llm.name, embedder.map(_.name).getOrElse("none"), llm.reachable())

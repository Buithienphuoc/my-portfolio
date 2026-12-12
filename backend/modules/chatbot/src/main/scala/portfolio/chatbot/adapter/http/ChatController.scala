package portfolio.chatbot.adapter.http

import java.util.UUID

import scala.concurrent.{ExecutionContext, Future}
import scala.util.Try

import play.api.libs.json.*
import play.api.mvc.*
import portfolio.chatbot.application.{AskAssistant, KnowledgeStatus, ManageKnowledge}
import portfolio.chatbot.domain.*
import portfolio.core.DomainError
import portfolio.platform.{AdminAuth, Http, RateLimiter}

object ChatJson:
  given Writes[SourceRef] = Json.writes[SourceRef]
  given Writes[ChatAnswer] = Json.writes[ChatAnswer]
  given Writes[ChatTurn] = Writes(t => Json.obj("role" -> t.role.toString, "content" -> t.content))
  given Writes[IndexReport] = Json.writes[IndexReport]
  given Writes[KnowledgeStatus] = Json.writes[KnowledgeStatus]

final case class AskRequest(sessionId: Option[String], message: String)

/** Inbound HTTP adapter. LLM calls block, so they run on a dedicated execution context. */
final class ChatController(cc: ControllerComponents, assistant: AskAssistant, knowledge: ManageKnowledge, admin: AdminAuth,
                           limiter: RateLimiter, blocking: ExecutionContext) extends AbstractController(cc):
  import ChatJson.given
  private given Reads[AskRequest] = Json.reads[AskRequest]

  def ask: Action[JsValue] = Action.async(parse.json(maxLength = 16 * 1024)) { request =>
    Http.parse[AskRequest](request) match
      case Left(bad) => Future.successful(bad)
      case Right(req) =>
        val ip = Http.clientIpHash(request)
        limiter.check(ip) match
          case Some(wait) => Future.successful(Http.error(DomainError.RateLimited(wait)))
          case None =>
            val session = req.sessionId.flatMap(s => Try(UUID.fromString(s)).toOption)
            Future(Http.respond(assistant.ask(session, req.message, ip)))(using blocking)
  }

  def history(sessionId: String): Action[AnyContent] = Action {
    Try(UUID.fromString(sessionId)).toOption.fold(Http.error(DomainError.NotFound("Session")))(id =>
      Ok(Json.toJson(assistant.history(id))))
  }

  def reindex: Action[AnyContent] = admin.async(Future(Ok(Json.toJson(knowledge.reindex())))(using blocking))

  def status: Action[AnyContent] = Action.async(Future(Ok(Json.toJson(knowledge.status())))(using blocking))

package portfolio.mailbox.adapter.http

import play.api.libs.json.*
import play.api.mvc.*
import portfolio.mailbox.application.MailboxUseCases
import portfolio.mailbox.domain.*
import portfolio.platform.{AdminAuth, Http}

object MailboxJson:
  given Format[MessageStatus] = Format(
    Reads.StringReads.collect(JsonValidationError("NEW, READ, ARCHIVED or SPAM"))(Function.unlift(s => MessageStatus.values.find(_.toString == s))),
    Writes(s => JsString(s.toString)))
  given Reads[NewMessage] = Json.using[Json.WithDefaultValues].reads[NewMessage]
  given Writes[GuestMessage] = Json.writes[GuestMessage]

final class MailboxController(cc: ControllerComponents, mailbox: MailboxUseCases, admin: AdminAuth) extends AbstractController(cc):
  import MailboxJson.given

  def send: Action[JsValue] = Action(parse.json(maxLength = 32 * 1024)) { request =>
    Http.parse[NewMessage](request).fold(identity, m =>
      Http.created(mailbox.send(m, Sender(Http.clientIpHash(request), Http.userAgent(request))).map(id =>
        Json.obj("id" -> id, "message" -> "Transmission received. Thank you!"))))
  }

  def inbox(status: Option[String]): Action[AnyContent] = admin {
    val st = status.flatMap(s => MessageStatus.values.find(_.toString == s))
    Ok(Json.obj("unread" -> mailbox.unreadCount(), "messages" -> mailbox.inbox(st)))
  }

  def mark(id: Long): Action[JsValue] = admin(parse.json) { request =>
    (request.body \ "status").validate[MessageStatus].asEither match
      case Left(_)  => BadRequest(Json.obj("error" -> "invalid", "fields" -> Json.obj("status" -> "NEW, READ, ARCHIVED or SPAM")))
      case Right(s) => mailbox.mark(id, s).fold(Http.error, _ => NoContent)
  }

  def delete(id: Long): Action[AnyContent] = admin(mailbox.delete(id).fold(Http.error, _ => NoContent))

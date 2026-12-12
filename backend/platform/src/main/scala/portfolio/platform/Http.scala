package portfolio.platform

import java.security.MessageDigest

import play.api.libs.json.*
import play.api.mvc.*
import play.api.mvc.Results.*
import portfolio.core.DomainError

/** Helpers shared by the HTTP adapters of every module. */
object Http:
  def error(e: DomainError): Result = e match
    case DomainError.NotFound(what)        => NotFound(Json.obj("error" -> "not_found", "message" -> s"$what not found"))
    case DomainError.Invalid(fields)       => BadRequest(Json.obj("error" -> "invalid", "fields" -> fields))
    case DomainError.RateLimited(retry)    =>
      TooManyRequests(Json.obj("error" -> "rate_limited", "retryAfterSeconds" -> retry)).withHeaders("Retry-After" -> retry.toString)
    case DomainError.Unavailable(reason)   => ServiceUnavailable(Json.obj("error" -> "unavailable", "message" -> reason))

  def respond[A: Writes](r: Either[DomainError, A]): Result = r.fold(error, a => Ok(Json.toJson(a)))

  def created[A: Writes](r: Either[DomainError, A]): Result = r.fold(error, a => Created(Json.toJson(a)))

  /** Parses the JSON body with `reads`, answering 400 with field errors when it does not fit. */
  def parse[A](request: Request[JsValue])(using reads: Reads[A]): Either[Result, A] =
    request.body.validate[A].asEither.left.map { errs =>
      BadRequest(Json.obj("error" -> "invalid", "fields" -> JsObject(errs.map { case (path, es) =>
        path.toString.stripPrefix("/") -> JsString(es.headOption.map(_.message).getOrElse("invalid"))
      })))
    }

  /** SHA-256 of the client IP: enough for rate limiting without storing the address itself. */
  def clientIpHash(request: RequestHeader): String =
    val md = MessageDigest.getInstance("SHA-256")
    md.digest(("portfolio:" + request.remoteAddress).getBytes("UTF-8")).map("%02x".format(_)).mkString

  def userAgent(request: RequestHeader): Option[String] = request.headers.get("User-Agent").map(_.take(400))

/**
 * Protects the admin endpoints with a bearer token taken from the ADMIN_TOKEN environment variable.
 * When no token is configured, admin endpoints are closed.
 */
final class AdminAuth(token: Option[String], parsers: PlayBodyParsers)(using ec: scala.concurrent.ExecutionContext)
    extends ActionBuilder[Request, AnyContent]:
  override def parser: BodyParser[AnyContent] = parsers.defaultBodyParser
  override protected def executionContext: scala.concurrent.ExecutionContext = ec

  private def constantTimeEquals(a: String, b: String): Boolean =
    MessageDigest.isEqual(a.getBytes("UTF-8"), b.getBytes("UTF-8"))

  override def invokeBlock[A](request: Request[A], block: Request[A] => scala.concurrent.Future[Result]) =
    val provided = request.headers.get("Authorization").map(_.stripPrefix("Bearer ").trim)
    (token, provided) match
      case (Some(t), Some(g)) if t.nonEmpty && constantTimeEquals(t, g) => block(request)
      case _ => scala.concurrent.Future.successful(Unauthorized(Json.obj("error" -> "unauthorized")))

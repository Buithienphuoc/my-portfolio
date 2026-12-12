package portfolio.core

/** Errors every module can return from its use cases. HTTP adapters map them to status codes. */
enum DomainError:
  case NotFound(what: String)
  case Invalid(fieldErrors: Map[String, String])
  case RateLimited(retryAfterSeconds: Int)
  case Unavailable(reason: String)

object DomainError:
  def invalid(field: String, message: String): DomainError = Invalid(Map(field -> message))

type Result[A] = Either[DomainError, A]

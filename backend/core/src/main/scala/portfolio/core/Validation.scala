package portfolio.core

import java.net.URI
import scala.util.Try

/** Small, dependency-free validation helpers that collect every field error at once. */
final class Validator:
  private val errors = scala.collection.mutable.LinkedHashMap.empty[String, String]

  def require(field: String, ok: Boolean, message: => String): Validator =
    if !ok && !errors.contains(field) then errors(field) = message
    this

  def result[A](value: => A): Result[A] =
    if errors.isEmpty then Right(value) else Left(DomainError.Invalid(errors.toMap))

object Validation:
  private val EmailRe = """^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$""".r
  private val SlugRe  = """^[a-z0-9]+(?:-[a-z0-9]+)*$""".r

  def isEmail(s: String): Boolean = s.length <= 255 && EmailRe.matches(s)

  def isSlug(s: String): Boolean = s.length <= 160 && SlugRe.matches(s)

  def isHttpUrl(s: String): Boolean =
    s.length <= 300 && Try(URI(s)).toOption.exists(u =>
      Option(u.getScheme).exists(sc => sc == "http" || sc == "https") && Option(u.getHost).exists(_.nonEmpty))

  /** facebook.com, fb.com, m.facebook.com, fb.me ... */
  def isFacebookUrl(s: String): Boolean =
    isHttpUrl(s) && Try(URI(s).getHost.toLowerCase).toOption.exists { h =>
      val host = h.stripPrefix("www.").stripPrefix("m.").stripPrefix("web.")
      host == "facebook.com" || host == "fb.com" || host == "fb.me"
    }

  def slugify(s: String): String =
    java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
      .replaceAll("\\p{M}", "").replace('đ', 'd').replace('Đ', 'D')
      .toLowerCase.replaceAll("[^a-z0-9]+", "-").stripPrefix("-").stripSuffix("-").take(160)

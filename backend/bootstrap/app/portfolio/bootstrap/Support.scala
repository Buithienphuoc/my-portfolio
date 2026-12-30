package portfolio.bootstrap

import scala.util.Try

import anorm.*
import play.api.{Environment, Logger}
import play.api.libs.json.Json
import play.api.mvc.*
import portfolio.core.Result
import portfolio.media.application.MediaUseCases
import portfolio.media.domain.MediaAsset
import portfolio.platform.Db
import portfolio.post.application.PostUseCases
import portfolio.post.domain.{Post, PostDraft}

/** Loads binary seed data (images) that SQL migrations cannot carry comfortably. */
object Seeder:
  private val images = List(
    ("avatar-presenting-wider", "Phuoc Bui"),
    ("bosch-milestone-award", "Bosch Milestone Merit Award, 5 Years of Dedication, 2021 - 2026")
  )

  def seedMedia(media: MediaUseCases, env: Environment, log: Logger): Unit =
    images.foreach { (slug, alt) =>
      env.resourceAsStream(s"seed/$slug.jpg").foreach { in =>
        try
          media.ensure(MediaAsset(slug, s"$slug.jpg", "image/jpeg", in.readAllBytes(), Some(alt)))
          log.info(s"Seed: $slug ready")
        finally in.close()
      }
    }

/** Decorator: any change to posts triggers a knowledge re-index, without the post module knowing about the chatbot. */
final class ReindexingPostUseCases(inner: PostUseCases, onChange: () => Unit) extends PostUseCases:
  private def after[A](r: Result[A]): Result[A] = { if r.isRight then onChange(); r }
  def published(tag: Option[String]): List[Post] = inner.published(tag)
  def publishedBySlug(slug: String): Result[Post] = inner.publishedBySlug(slug)
  def all(): List[Post] = inner.all()
  def create(d: PostDraft): Result[Post] = after(inner.create(d))
  def update(id: Long, d: PostDraft): Result[Post] = after(inner.update(id, d))
  def delete(id: Long): Result[Unit] = after(inner.delete(id))

final class HealthController(cc: ControllerComponents, db: Db) extends AbstractController(cc):
  def health: Action[AnyContent] = Action {
    val dbOk = Try(db.withConnection { implicit c => SQL"SELECT 1".as(SqlParser.scalar[Int].single) == 1 }).getOrElse(false)
    if dbOk then Ok(Json.obj("status" -> "ok")) else ServiceUnavailable(Json.obj("status" -> "db_down"))
  }

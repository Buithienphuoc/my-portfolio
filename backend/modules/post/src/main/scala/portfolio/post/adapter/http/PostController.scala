package portfolio.post.adapter.http

import play.api.libs.json.*
import play.api.mvc.*
import portfolio.core.Tag
import portfolio.platform.{AdminAuth, Http}
import portfolio.post.application.PostUseCases
import portfolio.post.domain.*

object PostJson:
  given Writes[Tag] = Json.writes[Tag]
  given Format[PostStatus] = Format(
    Reads.StringReads.collect(JsonValidationError("DRAFT, PUBLISHED or ARCHIVED"))(Function.unlift(s => PostStatus.values.find(_.toString == s))),
    Writes(s => JsString(s.toString)))
  given Writes[Post] = Writes { p =>
    Json.writes[Post].writes(p).as[JsObject] ++ Json.obj(
      "readingMinutes" -> p.readingMinutes,
      "coverUrl" -> p.coverSlug.map(s => s"/api/media/$s"))
  }
  given Reads[PostDraft] = Json.using[Json.WithDefaultValues].reads[PostDraft]

final class PostController(cc: ControllerComponents, posts: PostUseCases, admin: AdminAuth) extends AbstractController(cc):
  import PostJson.given

  /** Public list omits the body to keep the payload small. */
  def list(tag: Option[String]): Action[AnyContent] = Action {
    Ok(Json.toJson(posts.published(tag).map(p => Json.toJson(p).as[JsObject] - "bodyMd")))
  }

  def get(slug: String): Action[AnyContent] = Action(Http.respond(posts.publishedBySlug(slug)))

  def adminList: Action[AnyContent] = admin(Ok(Json.toJson(posts.all())))

  def create: Action[JsValue] = admin(parse.json) { r => Http.parse[PostDraft](r).fold(identity, d => Http.created(posts.create(d))) }

  def update(id: Long): Action[JsValue] = admin(parse.json) { r => Http.parse[PostDraft](r).fold(identity, d => Http.respond(posts.update(id, d))) }

  def delete(id: Long): Action[AnyContent] = admin(posts.delete(id).fold(Http.error, _ => NoContent))

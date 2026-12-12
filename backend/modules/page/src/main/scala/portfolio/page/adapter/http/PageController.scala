package portfolio.page.adapter.http

import play.api.libs.json.*
import play.api.mvc.*
import portfolio.page.application.{PageEdit, PageUseCases}
import portfolio.page.domain.*
import portfolio.platform.{AdminAuth, Http}

object PageJson:
  given Writes[Page] = Json.writes[Page]
  given Writes[NavItem] = Json.writes[NavItem]
  given Reads[PageEdit] = Json.reads[PageEdit]

final class PageController(cc: ControllerComponents, pages: PageUseCases, admin: AdminAuth) extends AbstractController(cc):
  import PageJson.given

  def get(slug: String): Action[AnyContent] = Action(Http.respond(pages.bySlug(slug)))

  def navigation: Action[AnyContent] = Action(Ok(Json.toJson(pages.navigation())))

  def update(slug: String): Action[JsValue] = admin(parse.json) { request =>
    Http.parse[PageEdit](request).fold(identity, e => Http.respond(pages.update(slug, e)))
  }

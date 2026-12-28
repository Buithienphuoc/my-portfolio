package portfolio.profile.adapter.http

import play.api.libs.json.*
import play.api.mvc.*
import portfolio.platform.Http
import portfolio.profile.application.ProfileUseCases
import portfolio.profile.domain.*

object ProfileJson:
  given Writes[ExperienceKind] = Writes(k => JsString(k.toString))
  given Writes[ExperienceItem] = Json.writes[ExperienceItem]
  given Writes[Experience] = Writes(e => Json.writes[Experience].writes(e).as[JsObject] + ("current" -> JsBoolean(e.isCurrent)))
  given Writes[Education] = Json.writes[Education]
  given Writes[SkillCategory] = Json.writes[SkillCategory]
  given Writes[Award] = Writes { a =>
    Json.writes[Award].writes(a).as[JsObject] + ("imageUrl" -> a.imageSlug.fold[JsValue](JsNull)(s => JsString(s"/api/media/$s")))
  }
  given Writes[Profile] = Writes { p =>
    Json.writes[Profile].writes(p).as[JsObject] + ("avatarUrl" -> p.avatarSlug.fold[JsValue](JsNull)(s => JsString(s"/api/media/$s")))
  }
  given Writes[Resume] = Json.writes[Resume]

final class ProfileController(cc: ControllerComponents, profile: ProfileUseCases) extends AbstractController(cc):
  import ProfileJson.given

  def resume: Action[AnyContent] = Action(Http.respond(profile.resume()))

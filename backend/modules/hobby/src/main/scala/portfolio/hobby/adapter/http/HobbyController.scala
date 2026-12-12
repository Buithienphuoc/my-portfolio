package portfolio.hobby.adapter.http

import play.api.libs.json.*
import play.api.mvc.*
import portfolio.hobby.application.HobbyUseCases
import portfolio.hobby.domain.*
import portfolio.platform.Http

object HobbyJson:
  given Writes[BookHighlight] = Json.writes[BookHighlight]
  given Writes[Book] = Json.writes[Book]
  given Writes[Hobby] = Json.writes[Hobby]

final class HobbyController(cc: ControllerComponents, hobbies: HobbyUseCases) extends AbstractController(cc):
  import HobbyJson.given

  def list: Action[AnyContent] = Action(Ok(Json.toJson(hobbies.all())))

  def book(slug: String): Action[AnyContent] = Action(Http.respond(hobbies.book(slug)))

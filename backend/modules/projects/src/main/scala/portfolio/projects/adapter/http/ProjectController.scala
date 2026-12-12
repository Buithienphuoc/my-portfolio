package portfolio.projects.adapter.http

import play.api.libs.json.*
import play.api.mvc.*
import portfolio.core.Tag
import portfolio.platform.Http
import portfolio.projects.application.ProjectUseCases
import portfolio.projects.domain.Project

object ProjectJson:
  given Writes[Tag] = Json.writes[Tag]
  given Writes[Project] = Json.writes[Project]

final class ProjectController(cc: ControllerComponents, projects: ProjectUseCases) extends AbstractController(cc):
  import ProjectJson.given

  def list(category: Option[String], tag: Option[String]): Action[AnyContent] = Action {
    Ok(Json.obj("categories" -> projects.categories(), "projects" -> projects.list(category, tag)))
  }

  def get(slug: String): Action[AnyContent] = Action(Http.respond(projects.bySlug(slug)))

package portfolio.projects.application

import portfolio.core.*
import portfolio.projects.domain.Project

// ---- inbound port -----------------------------------------------------------------------------
trait ProjectUseCases:
  def list(category: Option[String], tag: Option[String]): List[Project]
  def bySlug(slug: String): Result[Project]
  def categories(): List[String]

// ---- outbound port ----------------------------------------------------------------------------
trait ProjectRepository:
  def all(): List[Project]
  def find(slug: String): Option[Project]

final class ProjectService(repo: ProjectRepository) extends ProjectUseCases:
  def list(category: Option[String], tag: Option[String]): List[Project] =
    repo.all()
      .filter(p => category.forall(c => p.category.equalsIgnoreCase(c)))
      .filter(p => tag.forall(t => p.tags.exists(_.slug == t)))

  def bySlug(slug: String): Result[Project] = repo.find(slug).toRight(DomainError.NotFound(s"Project '$slug'"))

  def categories(): List[String] = repo.all().map(_.category).distinct

package portfolio.page.application

import portfolio.core.*
import portfolio.page.domain.*

// ---- inbound port -----------------------------------------------------------------------------
trait PageUseCases:
  def bySlug(slug: String): Result[Page]
  def navigation(): List[NavItem]
  def all(): List[Page]
  def update(slug: String, edit: PageEdit): Result[Page]

final case class PageEdit(title: String, subtitle: Option[String], bodyMd: String, metaDescription: Option[String])

// ---- outbound port ----------------------------------------------------------------------------
trait PageRepository:
  def find(slug: String): Option[Page]
  def published(): List[Page]
  def update(slug: String, edit: PageEdit): Boolean

final class PageService(repo: PageRepository) extends PageUseCases:
  def bySlug(slug: String): Result[Page] = repo.find(slug).toRight(DomainError.NotFound(s"Page '$slug'"))

  def navigation(): List[NavItem] = repo.published().filter(_.showInNav).sortBy(_.navOrder).map(p => NavItem(p.slug, p.navLabel))

  def all(): List[Page] = repo.published()

  def update(slug: String, edit: PageEdit): Result[Page] =
    Validator()
      .require("title", edit.title.trim.nonEmpty && edit.title.length <= 160, "Title is required (max 160 characters)")
      .require("subtitle", edit.subtitle.forall(_.length <= 300), "Max 300 characters")
      .result(edit)
      .flatMap(e => if repo.update(slug, e) then bySlug(slug) else Left(DomainError.NotFound(s"Page '$slug'")))

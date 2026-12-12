package portfolio.page.adapter.persistence

import anorm.*
import anorm.SqlParser.*
import portfolio.page.application.{PageEdit, PageRepository}
import portfolio.page.domain.Page
import portfolio.platform.Db

final class PgPageRepository(db: Db) extends PageRepository:
  private val cols = "slug, nav_label, title, subtitle, body_md, meta_description, nav_order, show_in_nav"
  private val parser: RowParser[Page] =
    (str("slug") ~ str("nav_label") ~ str("title") ~ get[Option[String]]("subtitle") ~ str("body_md") ~
      get[Option[String]]("meta_description") ~ int("nav_order") ~ bool("show_in_nav")).map {
      case s ~ n ~ t ~ st ~ b ~ m ~ o ~ show => Page(s, n, t, st, b, m, o, show)
    }

  def find(slug: String): Option[Page] = db.withConnection { implicit c =>
    SQL(s"SELECT $cols FROM page WHERE slug = {slug} AND is_published").on("slug" -> slug).as(parser.singleOpt)
  }

  def published(): List[Page] = db.withConnection { implicit c =>
    SQL(s"SELECT $cols FROM page WHERE is_published ORDER BY nav_order, id").as(parser.*)
  }

  def update(slug: String, e: PageEdit): Boolean = db.withConnection { implicit c =>
    SQL"""UPDATE page SET title = ${e.title}, subtitle = ${e.subtitle}, body_md = ${e.bodyMd},
          meta_description = ${e.metaDescription}, updated_at = now() WHERE slug = $slug""".executeUpdate() == 1
  }

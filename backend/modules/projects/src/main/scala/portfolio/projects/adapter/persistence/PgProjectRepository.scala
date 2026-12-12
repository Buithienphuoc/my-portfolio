package portfolio.projects.adapter.persistence

import anorm.*
import anorm.SqlParser.*
import portfolio.core.Tag
import portfolio.platform.Db
import portfolio.projects.application.ProjectRepository
import portfolio.projects.domain.Project

final class PgProjectRepository(db: Db) extends ProjectRepository:

  private def load(where: String, params: NamedParameter*): List[Project] = db.withConnection { implicit c =>
    val highlights = SQL"SELECT project_id, text FROM project_highlight ORDER BY sort_order, id"
      .as((long("project_id") ~ str("text")).map { case id ~ t => id -> t }.*).groupMap(_._1)(_._2)
    val tags = SQL"SELECT pt.project_id, t.slug, t.name FROM project_tag pt JOIN tag t ON t.id = pt.tag_id ORDER BY t.name"
      .as((long("project_id") ~ str("slug") ~ str("name")).map { case id ~ s ~ n => id -> Tag(s, n) }.*).groupMap(_._1)(_._2)
    SQL(s"""SELECT id, slug, name, repo_full_name, repo_url, primary_language, category, context, period_label, my_role,
                   tagline, summary_md, is_fork, is_featured
            FROM project $where ORDER BY sort_order, id""").on(params*).as(
      (long("id") ~ str("slug") ~ str("name") ~ str("repo_full_name") ~ str("repo_url") ~ get[Option[String]]("primary_language") ~
        str("category") ~ get[Option[String]]("context") ~ get[Option[String]]("period_label") ~ get[Option[String]]("my_role") ~
        str("tagline") ~ str("summary_md") ~ bool("is_fork") ~ bool("is_featured")).map {
        case id ~ slug ~ name ~ full ~ url ~ lang ~ cat ~ ctx ~ period ~ role ~ tagline ~ summary ~ fork ~ featured =>
          Project(slug, name, full, url, lang, cat, ctx, period, role, tagline, summary, fork, featured,
            highlights.getOrElse(id, Nil).toList, tags.getOrElse(id, Nil).toList)
      }.*)
  }

  def all(): List[Project] = load("")

  def find(slug: String): Option[Project] = load("WHERE slug = {slug}", "slug" -> slug).headOption

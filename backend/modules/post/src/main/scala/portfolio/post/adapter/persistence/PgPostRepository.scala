package portfolio.post.adapter.persistence

import java.sql.Connection
import java.time.Instant

import anorm.*
import anorm.SqlParser.*
import portfolio.core.{Tag, Validation}
import portfolio.platform.Db
import portfolio.post.application.PostRepository
import portfolio.post.domain.*

final class PgPostRepository(db: Db) extends PostRepository:

  private def load(where: String, params: NamedParameter*)(using c: Connection): List[Post] =
    val tags = SQL"SELECT pt.post_id, t.slug, t.name FROM post_tag pt JOIN tag t ON t.id = pt.tag_id ORDER BY t.name"
      .as((long("post_id") ~ str("slug") ~ str("name")).map { case id ~ s ~ n => id -> Tag(s, n) }.*).groupMap(_._1)(_._2)
    SQL(s"""SELECT id, slug, title, excerpt, body_md, cover_slug, status::text AS status, published_at, updated_at
            FROM post $where ORDER BY coalesce(published_at, created_at) DESC, id DESC""").on(params*).as(
      (long("id") ~ str("slug") ~ str("title") ~ str("excerpt") ~ str("body_md") ~ get[Option[String]]("cover_slug") ~
        str("status") ~ get[Option[Instant]]("published_at") ~ get[Instant]("updated_at")).map {
        case id ~ s ~ t ~ e ~ b ~ cov ~ st ~ pub ~ upd =>
          Post(id, s, t, e, b, cov, PostStatus.valueOf(st), pub, upd, tags.getOrElse(id, Nil).toList)
      }.*)

  def list(onlyPublished: Boolean): List[Post] = db.withConnection { implicit c =>
    load(if onlyPublished then "WHERE status = 'PUBLISHED'" else "")
  }

  def findBySlug(slug: String): Option[Post] = db.withConnection { implicit c => load("WHERE slug = {s}", "s" -> slug).headOption }

  def findById(id: Long): Option[Post] = db.withConnection { implicit c => load("WHERE id = {id}", "id" -> id).headOption }

  def slugTaken(slug: String, exceptId: Option[Long]): Boolean = db.withConnection { implicit c =>
    SQL"SELECT count(*) FROM post WHERE slug = $slug AND id <> ${exceptId.getOrElse(-1L)}".as(scalar[Long].single) > 0
  }

  private def setTags(postId: Long, tags: List[String])(using c: Connection): Unit =
    SQL"DELETE FROM post_tag WHERE post_id = $postId".executeUpdate()
    tags.distinct.foreach { t =>
      SQL"INSERT INTO tag (slug, name) VALUES ($t, ${t.split('-').map(_.capitalize).mkString(" ")}) ON CONFLICT (slug) DO NOTHING".executeUpdate()
      SQL"INSERT INTO post_tag (post_id, tag_id) SELECT $postId, id FROM tag WHERE slug = $t ON CONFLICT DO NOTHING".executeUpdate()
    }

  def insert(slug: String, d: PostDraft, publishedAt: Option[Instant]): Long = db.withTransaction { implicit c =>
    val id = SQL"""INSERT INTO post (slug, title, excerpt, body_md, cover_slug, status, published_at)
                   VALUES ($slug, ${d.title}, ${d.excerpt}, ${d.bodyMd}, ${d.coverSlug}, CAST(${d.status.toString} AS post_status), $publishedAt)
                   RETURNING id""".as(scalar[Long].single)
    setTags(id, d.tags.filter(Validation.isSlug))
    id
  }

  def update(id: Long, slug: String, d: PostDraft, publishedAt: Option[Instant]): Unit = db.withTransaction { implicit c =>
    SQL"""UPDATE post SET slug = $slug, title = ${d.title}, excerpt = ${d.excerpt}, body_md = ${d.bodyMd},
          cover_slug = ${d.coverSlug}, status = CAST(${d.status.toString} AS post_status), published_at = $publishedAt,
          updated_at = now() WHERE id = $id""".executeUpdate()
    setTags(id, d.tags.filter(Validation.isSlug))
  }

  def delete(id: Long): Boolean = db.withConnection { implicit c => SQL"DELETE FROM post WHERE id = $id".executeUpdate() == 1 }

package portfolio.hobby.adapter.persistence

import anorm.*
import anorm.SqlParser.*
import portfolio.hobby.application.HobbyRepository
import portfolio.hobby.domain.*
import portfolio.platform.Db

final class PgHobbyRepository(db: Db) extends HobbyRepository:

  def hobbies(): List[Hobby] = db.withConnection { implicit c =>
    val highlights = SQL"SELECT book_id, label, formula, person, detail_md FROM book_highlight ORDER BY sort_order, id"
      .as((long("book_id") ~ str("label") ~ get[Option[String]]("formula") ~ get[Option[String]]("person") ~ str("detail_md")).map {
        case id ~ l ~ f ~ p ~ d => id -> BookHighlight(l, f, p, d)
      }.*).groupMap(_._1)(_._2)
    val books = SQL"""SELECT id, hobby_id, slug, title, subtitle, author, published_year, local_title, summary_md, takeaway_md
                      FROM book ORDER BY sort_order, id""".as(
      (long("id") ~ get[Option[Long]]("hobby_id") ~ str("slug") ~ str("title") ~ get[Option[String]]("subtitle") ~ str("author") ~
        get[Option[Int]]("published_year") ~ get[Option[String]]("local_title") ~ str("summary_md") ~ str("takeaway_md")).map {
        case id ~ hid ~ s ~ t ~ st ~ a ~ y ~ lt ~ sum ~ tk => hid -> Book(s, t, st, a, y, lt, sum, tk, highlights.getOrElse(id, Nil).toList)
      }.*).collect { case (Some(hid), b) => hid -> b }.groupMap(_._1)(_._2)
    SQL"SELECT id, slug, name, icon, tagline, body_md FROM hobby ORDER BY sort_order, id".as(
      (long("id") ~ str("slug") ~ str("name") ~ str("icon") ~ str("tagline") ~ str("body_md")).map {
        case id ~ s ~ n ~ i ~ t ~ b => Hobby(s, n, i, t, b, books.getOrElse(id, Nil).toList)
      }.*)
  }

package portfolio.profile.adapter.persistence

import java.time.LocalDate

import anorm.*
import anorm.SqlParser.*
import portfolio.platform.Db
import portfolio.profile.application.ProfileRepository
import portfolio.profile.domain.*

final class PgProfileRepository(db: Db) extends ProfileRepository:

  def profile(): Option[Profile] = db.withConnection { implicit c =>
    val goals = SQL"SELECT text FROM profile_goal ORDER BY sort_order, id".as(str("text").*)
    SQL"""SELECT full_name, headline, tagline, location, email, github_url, linkedin_url, avatar_slug, summary_md
          FROM profile WHERE id = 1""".as(
      (str("full_name") ~ str("headline") ~ get[Option[String]]("tagline") ~ get[Option[String]]("location") ~
        get[Option[String]]("email") ~ get[Option[String]]("github_url") ~ get[Option[String]]("linkedin_url") ~
        get[Option[String]]("avatar_slug") ~ str("summary_md")).map {
        case n ~ h ~ t ~ l ~ e ~ g ~ li ~ a ~ s => Profile(n, h, t, l, e, g, li, a, s, goals)
      }.singleOpt)
  }

  def experience(): List[Experience] = db.withConnection { implicit c =>
    val items = SQL"SELECT experience_id, title, detail_md FROM experience_item ORDER BY sort_order, id"
      .as((long("experience_id") ~ str("title") ~ str("detail_md")).map { case id ~ t ~ d => id -> ExperienceItem(t, d) }.*)
      .groupMap(_._1)(_._2)
    SQL"""SELECT id, kind::text AS kind, organization, role, location, period_label, start_date, end_date, summary_md
          FROM experience ORDER BY sort_order, id""".as(
      (long("id") ~ str("kind") ~ str("organization") ~ str("role") ~ get[Option[String]]("location") ~ str("period_label") ~
        get[LocalDate]("start_date") ~ get[Option[LocalDate]]("end_date") ~ str("summary_md")).map {
        case id ~ k ~ o ~ r ~ l ~ p ~ s ~ e ~ sum =>
          Experience(id, ExperienceKind.valueOf(k), o, r, l, p, s, e, sum, items.getOrElse(id, Nil))
      }.*)
  }

  def education(): List[Education] = db.withConnection { implicit c =>
    SQL"SELECT institution, degree, period_label, start_year, end_year, details_md FROM education ORDER BY sort_order, id".as(
      (str("institution") ~ str("degree") ~ str("period_label") ~ int("start_year") ~ get[Option[Int]]("end_year") ~ str("details_md")).map {
        case i ~ d ~ p ~ s ~ e ~ det => Education(i, d, p, s, e, det)
      }.*)
  }

  def skills(): List[SkillCategory] = db.withConnection { implicit c =>
    SQL"""SELECT c.name AS category, s.name AS skill FROM skill_category c JOIN skill s ON s.category_id = c.id
          ORDER BY c.sort_order, c.id, s.sort_order, s.id""".as((str("category") ~ str("skill")).map { case c ~ s => c -> s }.*)
      .foldLeft(Vector.empty[(String, Vector[String])]) { case (acc, (cat, skill)) =>
        if acc.lastOption.exists(_._1 == cat) then acc.init :+ (cat -> (acc.last._2 :+ skill)) else acc :+ (cat -> Vector(skill))
      }.map { case (c, ss) => SkillCategory(c, ss.toList) }.toList
  }

  def awards(): List[Award] = db.withConnection { implicit c =>
    SQL"SELECT title, issuer, period_label, details_md, image_slug, image_alt FROM award ORDER BY sort_order, id".as(
      (str("title") ~ str("issuer") ~ str("period_label") ~ str("details_md") ~ get[Option[String]]("image_slug") ~
        get[Option[String]]("image_alt")).map {
        case t ~ i ~ p ~ d ~ s ~ a => Award(t, i, p, d, s, a)
      }.*)
  }

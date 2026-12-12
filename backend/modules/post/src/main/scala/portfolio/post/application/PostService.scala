package portfolio.post.application

import java.time.Instant

import portfolio.core.*
import portfolio.post.domain.*

// ---- inbound port -----------------------------------------------------------------------------
trait PostUseCases:
  def published(tag: Option[String]): List[Post]
  def publishedBySlug(slug: String): Result[Post]
  def all(): List[Post]                                  // admin
  def create(draft: PostDraft): Result[Post]            // admin
  def update(id: Long, draft: PostDraft): Result[Post]  // admin
  def delete(id: Long): Result[Unit]                    // admin

// ---- outbound port ----------------------------------------------------------------------------
trait PostRepository:
  def list(onlyPublished: Boolean): List[Post]
  def findBySlug(slug: String): Option[Post]
  def findById(id: Long): Option[Post]
  def slugTaken(slug: String, exceptId: Option[Long]): Boolean
  def insert(slug: String, d: PostDraft, publishedAt: Option[Instant]): Long
  def update(id: Long, slug: String, d: PostDraft, publishedAt: Option[Instant]): Unit
  def delete(id: Long): Boolean

final class PostService(repo: PostRepository, now: () => Instant = () => Instant.now()) extends PostUseCases:

  def published(tag: Option[String]): List[Post] =
    repo.list(onlyPublished = true).filter(p => tag.forall(t => p.tags.exists(_.slug == t)))

  def publishedBySlug(slug: String): Result[Post] =
    repo.findBySlug(slug).filter(_.status == PostStatus.PUBLISHED).toRight(DomainError.NotFound(s"Post '$slug'"))

  def all(): List[Post] = repo.list(onlyPublished = false)

  private def validate(d: PostDraft, exceptId: Option[Long]): Result[(String, PostDraft)] =
    val slug = d.slug.map(_.trim).filter(_.nonEmpty).getOrElse(Validation.slugify(d.title))
    Validator()
      .require("title", d.title.trim.nonEmpty && d.title.length <= 200, "Title is required (max 200 characters)")
      .require("slug", Validation.isSlug(slug), "Use lowercase letters, digits and dashes")
      .require("slug", !repo.slugTaken(slug, exceptId), "Another post already uses this slug")
      .require("excerpt", d.excerpt.length <= 500, "Max 500 characters")
      .require("bodyMd", d.bodyMd.trim.nonEmpty, "The article body is required")
      .require("tags", d.tags.forall(Validation.isSlug), "Tags are slugs, e.g. 'scala'")
      .result(slug -> d.copy(title = d.title.trim))

  def create(draft: PostDraft): Result[Post] =
    validate(draft, None).flatMap { case (slug, d) =>
      val publishedAt = Option.when(d.status == PostStatus.PUBLISHED)(now())
      val id = repo.insert(slug, d, publishedAt)
      repo.findById(id).toRight(DomainError.NotFound("Post"))
    }

  def update(id: Long, draft: PostDraft): Result[Post] =
    repo.findById(id).toRight(DomainError.NotFound(s"Post $id")).flatMap { existing =>
      validate(draft, Some(id)).flatMap { case (slug, d) =>
        val publishedAt = existing.publishedAt.orElse(Option.when(d.status == PostStatus.PUBLISHED)(now()))
        repo.update(id, slug, d, publishedAt)
        repo.findById(id).toRight(DomainError.NotFound("Post"))
      }
    }

  def delete(id: Long): Result[Unit] = if repo.delete(id) then Right(()) else Left(DomainError.NotFound(s"Post $id"))

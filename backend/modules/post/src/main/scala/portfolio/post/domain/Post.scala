package portfolio.post.domain

import java.time.Instant

import portfolio.core.Tag

enum PostStatus:
  case DRAFT, PUBLISHED, ARCHIVED

final case class Post(
  id: Long,
  slug: String,
  title: String,
  excerpt: String,
  bodyMd: String,
  coverSlug: Option[String],
  status: PostStatus,
  publishedAt: Option[Instant],
  updatedAt: Instant,
  tags: List[Tag]
):
  /** About 200 words per minute. */
  def readingMinutes: Int = (bodyMd.split("\\s+").length / 200.0).ceil.toInt.max(1)

/** What an editor sends to create or change a post. */
final case class PostDraft(slug: Option[String], title: String, excerpt: String, bodyMd: String,
                           coverSlug: Option[String], status: PostStatus, tags: List[String])

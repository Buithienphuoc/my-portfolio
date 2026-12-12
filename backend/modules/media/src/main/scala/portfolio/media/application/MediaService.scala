package portfolio.media.application

import portfolio.core.*
import portfolio.media.domain.MediaAsset

// ---- inbound port -----------------------------------------------------------------------------
trait MediaUseCases:
  def get(slug: String): Result[MediaAsset]
  def upload(asset: MediaAsset): Result[String]
  /** Stores the asset only if no asset with that slug exists yet (used by start-up seeding). */
  def ensure(asset: MediaAsset): Unit

// ---- outbound port ----------------------------------------------------------------------------
trait MediaRepository:
  def find(slug: String): Option[MediaAsset]
  def exists(slug: String): Boolean
  def upsert(asset: MediaAsset): Unit

final class MediaService(repo: MediaRepository) extends MediaUseCases:
  private val allowedTypes = Set("image/jpeg", "image/png", "image/webp", "image/gif", "image/svg+xml")
  private val maxBytes = 5 * 1024 * 1024

  def get(slug: String): Result[MediaAsset] = repo.find(slug).toRight(DomainError.NotFound(s"Media '$slug'"))

  def upload(asset: MediaAsset): Result[String] =
    Validator()
      .require("slug", Validation.isSlug(asset.slug), "Use lowercase letters, digits and dashes")
      .require("contentType", allowedTypes(asset.contentType), "Only JPEG, PNG, WebP, GIF or SVG images")
      .require("data", asset.byteSize > 0 && asset.byteSize <= maxBytes, "Image must be between 1 byte and 5 MB")
      .result(asset)
      .map { a => repo.upsert(a); a.slug }

  def ensure(asset: MediaAsset): Unit = if !repo.exists(asset.slug) then repo.upsert(asset)

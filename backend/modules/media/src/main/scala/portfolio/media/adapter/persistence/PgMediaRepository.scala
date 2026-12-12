package portfolio.media.adapter.persistence

import anorm.*
import anorm.SqlParser.*
import portfolio.media.application.MediaRepository
import portfolio.media.domain.MediaAsset
import portfolio.platform.Db

final class PgMediaRepository(db: Db) extends MediaRepository:
  private val parser: RowParser[MediaAsset] =
    (str("slug") ~ str("filename") ~ str("content_type") ~ byteArray("data") ~ get[Option[String]]("alt_text")).map {
      case s ~ f ~ ct ~ d ~ alt => MediaAsset(s, f, ct, d, alt)
    }

  def find(slug: String): Option[MediaAsset] = db.withConnection { implicit c =>
    SQL"SELECT slug, filename, content_type, data, alt_text FROM media_asset WHERE slug = $slug".as(parser.singleOpt)
  }

  def exists(slug: String): Boolean = db.withConnection { implicit c =>
    SQL"SELECT count(*) FROM media_asset WHERE slug = $slug".as(scalar[Long].single) > 0
  }

  def upsert(a: MediaAsset): Unit = db.withConnection { implicit c =>
    SQL"""INSERT INTO media_asset (slug, filename, content_type, byte_size, data, alt_text)
          VALUES (${a.slug}, ${a.filename}, ${a.contentType}, ${a.byteSize}, ${a.data}, ${a.altText})
          ON CONFLICT (slug) DO UPDATE SET filename = EXCLUDED.filename, content_type = EXCLUDED.content_type,
            byte_size = EXCLUDED.byte_size, data = EXCLUDED.data, alt_text = EXCLUDED.alt_text, created_at = now()""".executeUpdate()
    ()
  }

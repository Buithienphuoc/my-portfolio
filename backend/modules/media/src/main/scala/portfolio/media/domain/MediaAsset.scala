package portfolio.media.domain

final case class MediaAsset(slug: String, filename: String, contentType: String, data: Array[Byte], altText: Option[String]):
  def byteSize: Int = data.length

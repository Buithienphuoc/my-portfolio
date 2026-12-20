package portfolio.hobby.domain

final case class BookHighlight(label: String, formula: Option[String], person: Option[String], detailMd: String)

final case class Book(
  slug: String,
  title: String,
  subtitle: Option[String],
  author: String,
  publishedYear: Option[Int],
  localTitle: Option[String],
  summaryMd: String,
  takeawayMd: String,
  highlights: List[BookHighlight]
)

final case class Hobby(slug: String, name: String, icon: String, tagline: String, bodyMd: String, books: List[Book])

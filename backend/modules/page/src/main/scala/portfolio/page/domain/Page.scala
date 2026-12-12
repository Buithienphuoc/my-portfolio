package portfolio.page.domain

final case class Page(
  slug: String,
  navLabel: String,
  title: String,
  subtitle: Option[String],
  bodyMd: String,
  metaDescription: Option[String],
  navOrder: Int,
  showInNav: Boolean
)

final case class NavItem(slug: String, label: String)

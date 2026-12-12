package portfolio.projects.domain

import portfolio.core.Tag

final case class Project(
  slug: String,
  name: String,
  repoFullName: String,
  repoUrl: String,
  primaryLanguage: Option[String],
  category: String,
  context: Option[String],
  periodLabel: Option[String],
  myRole: Option[String],
  tagline: String,
  summaryMd: String,
  isFork: Boolean,
  isFeatured: Boolean,
  highlights: List[String],
  tags: List[Tag]
)

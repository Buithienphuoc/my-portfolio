package portfolio.profile.domain

import java.time.LocalDate

final case class Profile(
  fullName: String,
  headline: String,
  tagline: Option[String],
  location: Option[String],
  email: Option[String],
  githubUrl: Option[String],
  linkedinUrl: Option[String],
  avatarSlug: Option[String],
  summaryMd: String,
  goals: List[String]
)

enum ExperienceKind:
  case WORK, LEADERSHIP, ADDITIONAL

final case class ExperienceItem(title: String, detailMd: String)

final case class Experience(
  id: Long,
  kind: ExperienceKind,
  organization: String,
  role: String,
  location: Option[String],
  periodLabel: String,
  startDate: LocalDate,
  endDate: Option[LocalDate],
  summaryMd: String,
  items: List[ExperienceItem]
):
  def isCurrent: Boolean = endDate.isEmpty

final case class Education(institution: String, degree: String, periodLabel: String, startYear: Int, endYear: Option[Int], detailsMd: String)

final case class SkillCategory(name: String, skills: List[String])

final case class Award(title: String, issuer: String, periodLabel: String, detailsMd: String, imageSlug: Option[String], imageAlt: Option[String])

/** The whole CV, as shown on the home page. */
final case class Resume(profile: Profile, experience: List[Experience], education: List[Education], skills: List[SkillCategory],
                        awards: List[Award])

package portfolio.profile.application

import portfolio.core.*
import portfolio.profile.domain.*

// ---- inbound port -----------------------------------------------------------------------------
trait ProfileUseCases:
  def resume(): Result[Resume]

// ---- outbound port ----------------------------------------------------------------------------
trait ProfileRepository:
  def profile(): Option[Profile]
  def experience(): List[Experience]
  def education(): List[Education]
  def skills(): List[SkillCategory]
  def awards(): List[Award]

final class ProfileService(repo: ProfileRepository) extends ProfileUseCases:
  def resume(): Result[Resume] =
    repo.profile().toRight(DomainError.NotFound("Profile")).map { p =>
      // Current jobs first, then most recent; the repository already orders by sort_order as a tie-break.
      val exp = repo.experience().sortBy(e => (e.kind.ordinal, e.endDate.isDefined, -e.startDate.toEpochDay))
      Resume(p, exp, repo.education(), repo.skills(), repo.awards())
    }

package portfolio.hobby.application

import portfolio.core.*
import portfolio.hobby.domain.*

// ---- inbound port -----------------------------------------------------------------------------
trait HobbyUseCases:
  def all(): List[Hobby]
  def book(slug: String): Result[Book]

// ---- outbound port ----------------------------------------------------------------------------
trait HobbyRepository:
  def hobbies(): List[Hobby]

final class HobbyService(repo: HobbyRepository) extends HobbyUseCases:
  def all(): List[Hobby] = repo.hobbies()

  def book(slug: String): Result[Book] =
    repo.hobbies().flatMap(_.books).find(_.slug == slug).toRight(DomainError.NotFound(s"Book '$slug'"))

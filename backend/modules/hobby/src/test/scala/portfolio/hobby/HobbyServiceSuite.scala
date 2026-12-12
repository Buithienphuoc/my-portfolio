package portfolio.hobby

import portfolio.core.DomainError
import portfolio.hobby.application.*
import portfolio.hobby.domain.*

class HobbyServiceSuite extends munit.FunSuite:
  val book = Book("five", "Five Equations", None, "Michael Guillen", Some(1995), None, "s", "t",
    List(BookHighlight("Gravity", Some("F = G·m₁·m₂ / r²"), Some("Isaac Newton"), "d")))
  val svc = HobbyService(() => List(Hobby("astronomy", "Astronomy", "orbit", "t", "b", List(book))))

  test("finds a book inside any hobby") { assertEquals(svc.book("five").map(_.author), Right("Michael Guillen")) }
  test("unknown book is NotFound") { assert(svc.book("nope").left.exists(_.isInstanceOf[DomainError.NotFound])) }

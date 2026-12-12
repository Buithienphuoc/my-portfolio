package portfolio.core

class ValidationSuite extends munit.FunSuite:
  test("email") {
    assert(Validation.isEmail("someone@example.com"))
    assert(!Validation.isEmail("not-an-email"))
  }
  test("facebook url") {
    assert(Validation.isFacebookUrl("https://www.facebook.com/some.one"))
    assert(Validation.isFacebookUrl("https://fb.com/someone"))
    assert(!Validation.isFacebookUrl("https://evil.com/facebook.com"))
    assert(!Validation.isFacebookUrl("javascript:alert(1)"))
  }
  test("slugify handles Vietnamese") {
    assertEquals(Validation.slugify("Xin chào Đà Nẵng!"), "xin-chao-da-nang")
  }
  test("markdown to plain text") {
    assertEquals(Markdown.toPlainText("## Title\n**bold** and [link](http://x)"), "Title\nbold and link")
  }
  test("validator collects errors") {
    val r = Validator().require("a", false, "bad a").require("b", false, "bad b").result(1)
    assertEquals(r, Left(DomainError.Invalid(Map("a" -> "bad a", "b" -> "bad b"))))
  }

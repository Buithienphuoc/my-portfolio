package portfolio.mailbox

import java.time.Instant

import portfolio.core.DomainError
import portfolio.mailbox.application.*
import portfolio.mailbox.domain.*

class MailboxServiceSuite extends munit.FunSuite:
  final class MemRepo extends MessageRepository:
    var rows = Vector.empty[(GuestMessage, String)]
    def insert(m: NewMessage, from: Sender, status: MessageStatus) =
      val id = rows.size + 1L
      rows :+= GuestMessage(id, m.senderName, m.email, m.facebookUrl, m.subject, m.content, status, Instant.now(), None) -> from.ipHash
      id
    def list(status: Option[MessageStatus]) = rows.map(_._1).filter(m => status.fold(m.status != MessageStatus.SPAM)(_ == m.status)).toList
    def setStatus(id: Long, s: MessageStatus) = rows.exists(_._1.id == id)
    def delete(id: Long) = rows.exists(_._1.id == id)
    def countByStatus(s: MessageStatus) = rows.count(_._1.status == s)
    def countRecentFrom(ip: String, mins: Int) = rows.count(_._2 == ip)

  val ok = NewMessage("Lan", "lan@example.com", Some("https://www.facebook.com/lan"), None, "Hello!")
  val from = Sender("ip1", None)

  test("valid message is stored as NEW") {
    val repo = MemRepo()
    assertEquals(MailboxService(repo).send(ok, from), Right(1L))
    assertEquals(repo.rows.head._1.status, MessageStatus.NEW)
  }

  test("invalid email and non-Facebook link are rejected with field errors") {
    val r = MailboxService(MemRepo()).send(ok.copy(email = "nope", facebookUrl = Some("https://evil.example/x")), from)
    r match
      case Left(DomainError.Invalid(f)) => assertEquals(f.keySet, Set("email", "facebookUrl"))
      case other => fail(s"unexpected $other")
  }

  test("honeypot marks the message as spam") {
    val repo = MemRepo()
    MailboxService(repo).send(ok.copy(website = Some("http://spam")), from)
    assertEquals(repo.rows.head._1.status, MessageStatus.SPAM)
  }

  test("more than the hourly limit from one address is rate limited") {
    val svc = MailboxService(MemRepo(), maxPerHour = 2)
    svc.send(ok, from); svc.send(ok, from)
    assertEquals(svc.send(ok, from), Left(DomainError.RateLimited(3600)))
  }

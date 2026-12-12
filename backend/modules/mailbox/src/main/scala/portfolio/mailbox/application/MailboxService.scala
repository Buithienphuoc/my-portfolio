package portfolio.mailbox.application

import portfolio.core.*
import portfolio.mailbox.domain.*

// ---- inbound port -----------------------------------------------------------------------------
trait MailboxUseCases:
  def send(message: NewMessage, from: Sender): Result[Long]
  def inbox(status: Option[MessageStatus]): List[GuestMessage]   // admin
  def mark(id: Long, status: MessageStatus): Result[Unit]        // admin
  def delete(id: Long): Result[Unit]                             // admin
  def unreadCount(): Int                                         // admin

// ---- outbound ports ---------------------------------------------------------------------------
trait MessageRepository:
  def insert(m: NewMessage, from: Sender, status: MessageStatus): Long
  def list(status: Option[MessageStatus]): List[GuestMessage]
  def setStatus(id: Long, status: MessageStatus): Boolean
  def delete(id: Long): Boolean
  def countByStatus(status: MessageStatus): Int
  def countRecentFrom(ipHash: String, withinMinutes: Int): Int

final class MailboxService(repo: MessageRepository, maxPerHour: Int = 5) extends MailboxUseCases:

  def send(m: NewMessage, from: Sender): Result[Long] =
    val clean = m.copy(
      senderName = m.senderName.trim, email = m.email.trim,
      facebookUrl = m.facebookUrl.map(_.trim).filter(_.nonEmpty),
      subject = m.subject.map(_.trim).filter(_.nonEmpty), content = m.content.trim)
    Validator()
      .require("senderName", clean.senderName.nonEmpty && clean.senderName.length <= 120, "Please tell me your name (max 120 characters)")
      .require("email", Validation.isEmail(clean.email), "Please enter a valid email address")
      .require("facebookUrl", clean.facebookUrl.forall(Validation.isFacebookUrl), "Please enter a facebook.com link")
      .require("subject", clean.subject.forall(_.length <= 200), "Max 200 characters")
      .require("content", clean.content.nonEmpty && clean.content.length <= 5000, "Message must be 1 to 5000 characters")
      .result(clean)
      .flatMap { msg =>
        if repo.countRecentFrom(from.ipHash, 60) >= maxPerHour then Left(DomainError.RateLimited(3600))
        else
          // Bots fill every field, including the hidden honeypot: keep their message out of the inbox.
          val status = if msg.website.exists(_.nonEmpty) then MessageStatus.SPAM else MessageStatus.NEW
          Right(repo.insert(msg, from, status))
      }

  def inbox(status: Option[MessageStatus]): List[GuestMessage] = repo.list(status)

  def mark(id: Long, status: MessageStatus): Result[Unit] =
    if repo.setStatus(id, status) then Right(()) else Left(DomainError.NotFound(s"Message $id"))

  def delete(id: Long): Result[Unit] = if repo.delete(id) then Right(()) else Left(DomainError.NotFound(s"Message $id"))

  def unreadCount(): Int = repo.countByStatus(MessageStatus.NEW)

package portfolio.mailbox.domain

import java.time.Instant

enum MessageStatus:
  case NEW, READ, ARCHIVED, SPAM

final case class GuestMessage(
  id: Long,
  senderName: String,
  email: String,
  facebookUrl: Option[String],
  subject: Option[String],
  content: String,
  status: MessageStatus,
  createdAt: Instant,
  readAt: Option[Instant]
)

/** What a visitor submits from the Mailbox page. `website` is a honeypot field that humans leave empty. */
final case class NewMessage(senderName: String, email: String, facebookUrl: Option[String], subject: Option[String],
                            content: String, website: Option[String] = None)

final case class Sender(ipHash: String, userAgent: Option[String])

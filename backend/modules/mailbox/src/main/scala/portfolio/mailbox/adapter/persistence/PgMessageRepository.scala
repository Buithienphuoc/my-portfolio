package portfolio.mailbox.adapter.persistence

import java.time.Instant

import anorm.*
import anorm.SqlParser.*
import portfolio.mailbox.application.MessageRepository
import portfolio.mailbox.domain.*
import portfolio.platform.Db

final class PgMessageRepository(db: Db) extends MessageRepository:
  private val parser: RowParser[GuestMessage] =
    (long("id") ~ str("sender_name") ~ str("email") ~ get[Option[String]]("facebook_url") ~ get[Option[String]]("subject") ~
      str("content") ~ str("status") ~ get[Instant]("created_at") ~ get[Option[Instant]]("read_at")).map {
      case id ~ n ~ e ~ fb ~ s ~ c ~ st ~ cr ~ rd => GuestMessage(id, n, e, fb, s, c, MessageStatus.valueOf(st), cr, rd)
    }

  def insert(m: NewMessage, from: Sender, status: MessageStatus): Long = db.withConnection { implicit c =>
    SQL"""INSERT INTO guest_message (sender_name, email, facebook_url, subject, content, status, client_ip_hash, user_agent)
          VALUES (${m.senderName}, ${m.email}, ${m.facebookUrl}, ${m.subject}, ${m.content},
                  CAST(${status.toString} AS message_status), ${from.ipHash}, ${from.userAgent})
          RETURNING id""".as(scalar[Long].single)
  }

  def list(status: Option[MessageStatus]): List[GuestMessage] = db.withConnection { implicit c =>
    val st = status.map(_.toString)
    SQL"""SELECT id, sender_name, email, facebook_url, subject, content, status::text AS status, created_at, read_at
          FROM guest_message
          WHERE (CAST($st AS text) IS NULL AND status <> 'SPAM') OR status::text = $st
          ORDER BY created_at DESC LIMIT 500""".as(parser.*)
  }

  def setStatus(id: Long, status: MessageStatus): Boolean = db.withConnection { implicit c =>
    SQL"""UPDATE guest_message SET status = CAST(${status.toString} AS message_status),
          read_at = CASE WHEN ${status.toString} = 'NEW' THEN NULL ELSE coalesce(read_at, now()) END
          WHERE id = $id""".executeUpdate() == 1
  }

  def delete(id: Long): Boolean = db.withConnection { implicit c => SQL"DELETE FROM guest_message WHERE id = $id".executeUpdate() == 1 }

  def countByStatus(status: MessageStatus): Int = db.withConnection { implicit c =>
    SQL"SELECT count(*) FROM guest_message WHERE status::text = ${status.toString}".as(scalar[Long].single).toInt
  }

  def countRecentFrom(ipHash: String, withinMinutes: Int): Int = db.withConnection { implicit c =>
    SQL"""SELECT count(*) FROM guest_message
          WHERE client_ip_hash = $ipHash AND created_at > now() - make_interval(mins => $withinMinutes)""".as(scalar[Long].single).toInt
  }

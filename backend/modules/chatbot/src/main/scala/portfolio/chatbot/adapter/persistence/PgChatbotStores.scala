package portfolio.chatbot.adapter.persistence

import java.sql.Connection
import java.util.UUID

import anorm.*
import anorm.SqlParser.*
import play.api.libs.json.Json
import portfolio.chatbot.application.{ChatHistory, KnowledgeStore}
import portfolio.chatbot.domain.*
import portfolio.platform.Db

object PgArrays:
  /** float4[] -> Array[Float]. */
  given Column[Array[Float]] = Column.nonNull { (value, meta) =>
    value match
      case a: java.sql.Array =>
        Right(a.getArray match
          case fs: Array[java.lang.Float]  => fs.map(_.floatValue)
          case ds: Array[java.lang.Double] => ds.map(_.floatValue)
          case other: Array[?]             => other.map(_.toString.toFloat))
      case other => Left(TypeDoesNotMatch(s"Cannot convert $other to Array[Float] for ${meta.column}"))
  }

final class PgKnowledgeStore(db: Db) extends KnowledgeStore:
  import PgArrays.given

  private def floatArray(c: Connection, v: Option[Array[Float]]): java.sql.Array | Null =
    v.map(a => c.createArrayOf("float4", a.map(f => java.lang.Float.valueOf(f): AnyRef))).orNull

  private val parser: RowParser[KnowledgeChunk] =
    (long("id") ~ str("source_type") ~ str("source_key") ~ str("source_title") ~ get[Option[String]]("source_url") ~
      int("chunk_index") ~ str("content") ~ str("content_hash") ~ get[Option[Array[Float]]]("embedding")).map {
      case id ~ t ~ k ~ title ~ url ~ i ~ content ~ hash ~ emb => KnowledgeChunk(id, t, k, title, url, i, content, hash, emb)
    }

  private val cols = "id, source_type, source_key, source_title, source_url, chunk_index, content, content_hash, embedding"

  def all(): List[KnowledgeChunk] = db.withConnection { implicit c =>
    SQL(s"SELECT $cols FROM knowledge_chunk ORDER BY source_type, source_key, chunk_index").as(parser.*)
  }

  def replaceAll(chunks: List[KnowledgeChunk], embeddingModel: Option[String]): Unit = db.withTransaction { c =>
    c.createStatement().execute("DELETE FROM knowledge_chunk")
    val ps = c.prepareStatement(
      """INSERT INTO knowledge_chunk (source_type, source_key, source_title, source_url, chunk_index, content, content_hash, embedding, embedding_model)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""")
    try
      chunks.foreach { k =>
        ps.setString(1, k.sourceType); ps.setString(2, k.sourceKey); ps.setString(3, k.title.take(300))
        ps.setString(4, k.url.orNull); ps.setInt(5, k.chunkIndex); ps.setString(6, k.content); ps.setString(7, k.contentHash)
        ps.setArray(8, floatArray(c, k.embedding)); ps.setString(9, k.embedding.flatMap(_ => embeddingModel).orNull)
        ps.addBatch()
      }
      ps.executeBatch()
    finally ps.close()
  }

  /** OR of the query's words, ranked by ts_rank: lenient enough for natural-language questions. */
  def fullTextSearch(query: String, limit: Int): List[ScoredChunk] =
    val words = query.toLowerCase.split("[^\\p{L}\\p{N}]+").filter(_.length > 2).distinct.take(12)
    if words.isEmpty then Nil
    else db.withConnection { implicit c =>
      val tsq = words.mkString(" | ")
      SQL(s"""SELECT $cols, ts_rank(search_vector, to_tsquery('simple', {q})) AS rank FROM knowledge_chunk
              WHERE search_vector @@ to_tsquery('simple', {q}) ORDER BY rank DESC LIMIT {limit}""")
        .on("q" -> tsq, "limit" -> limit)
        .as((parser ~ double("rank")).map { case k ~ r => ScoredChunk(k, r) }.*)
    }

  def counts(): (Int, Int) = db.withConnection { implicit c =>
    SQL"SELECT count(*) AS n, count(embedding) AS e FROM knowledge_chunk".as((long("n") ~ long("e")).map { case n ~ e => (n.toInt, e.toInt) }.single)
  }

final class PgChatHistory(db: Db) extends ChatHistory:
  private given sourceRefWrites: play.api.libs.json.OWrites[SourceRef] = Json.writes[SourceRef]

  def ensureSession(id: UUID, clientIpHash: String): Unit = db.withConnection { implicit c =>
    val sid = id.toString
    SQL"""INSERT INTO chat_session (id, client_ip_hash) VALUES (CAST($sid AS uuid), $clientIpHash)
          ON CONFLICT (id) DO UPDATE SET last_active_at = now()""".executeUpdate()
    ()
  }

  def recent(id: UUID, limit: Int): List[ChatTurn] = db.withConnection { implicit c =>
    val sid = id.toString
    SQL"""SELECT role::text AS role, content FROM (
            SELECT role, content, created_at, id FROM chat_message WHERE session_id = CAST($sid AS uuid) ORDER BY created_at DESC, id DESC LIMIT $limit
          ) t ORDER BY created_at, id""".as((str("role") ~ str("content")).map { case r ~ c => ChatTurn(ChatRole.valueOf(r), c) }.*)
  }

  def append(id: UUID, role: ChatRole, content: String, sources: List[SourceRef], trace: List[String], latencyMs: Option[Long]): Unit =
    db.withConnection { implicit c =>
      val src = Json.stringify(Json.toJson(sources))
      val tr  = Json.stringify(Json.toJson(trace))
      val sid = id.toString
      SQL"""INSERT INTO chat_message (session_id, role, content, sources, graph_trace, latency_ms)
            VALUES (CAST($sid AS uuid), CAST(${role.toString} AS chat_role), $content, CAST($src AS jsonb), CAST($tr AS jsonb), ${latencyMs.map(_.toInt)})""".executeUpdate()
      ()
    }

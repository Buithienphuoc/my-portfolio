package portfolio.chatbot.application

import java.security.MessageDigest

import portfolio.chatbot.domain.*

/**
 * Rebuilds the knowledge base: reads every document from `KnowledgeSource`, chunks it, and embeds the
 * chunks whose text changed (unchanged chunks keep their stored embedding). Without an embedding model
 * the chunks are still stored, and retrieval falls back to PostgreSQL full-text search.
 */
final class KnowledgeIndexer(source: KnowledgeSource, store: KnowledgeStore, embedder: Option[EmbeddingModel]):

  private def sha256(s: String): String =
    MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8")).map("%02x".format(_)).mkString

  def reindex(): IndexReport = synchronized {
    val docs = source.documents()
    val existing = store.all().map(c => c.contentHash -> c.embedding).toMap
    val fresh = docs.flatMap { d =>
      Chunker.split(d.text).zipWithIndex.map { case (text, i) =>
        // The title is repeated in each chunk so a chunk still makes sense on its own in the prompt.
        val content = s"${d.title}\n$text"
        KnowledgeChunk(0, d.sourceType, d.sourceKey, d.title, d.url, i, content, sha256(content), None)
      }
    }
    val reused = fresh.map(c => c.copy(embedding = existing.get(c.contentHash).flatten))
    val missing = reused.filter(_.embedding.isEmpty)

    val (embedded, error) = embedder match
      case None => (reused, None)
      case Some(model) if missing.isEmpty => (reused, None)
      case Some(model) =>
        missing.grouped(16).foldLeft[(Map[String, Array[Float]], Option[String])]((Map.empty, None)) {
          case ((acc, Some(err)), _) => (acc, Some(err))
          case ((acc, None), batch) =>
            model.embed(batch.map(_.content)) match
              case Right(vectors) => (acc ++ batch.map(_.contentHash).zip(vectors), None)
              case Left(err)      => (acc, Some(err))
        } match
          case (vectors, err) => (reused.map(c => c.embedding.fold(c.copy(embedding = vectors.get(c.contentHash)))(_ => c)), err)

    store.replaceAll(embedded, embedder.map(_.name))
    IndexReport(docs.size, embedded.size, embedded.count(_.embedding.isDefined),
      reused.count(_.embedding.isDefined), embedder.map(_.name), error)
  }

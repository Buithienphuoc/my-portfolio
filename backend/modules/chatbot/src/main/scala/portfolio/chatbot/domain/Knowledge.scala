package portfolio.chatbot.domain

/** A piece of site content the assistant may answer from, provided by another module through `KnowledgeSource`. */
final case class KnowledgeDocument(sourceType: String, sourceKey: String, title: String, url: Option[String], text: String)

/** A slice of a document, small enough to put in the model's prompt. */
final case class KnowledgeChunk(
  id: Long,
  sourceType: String,
  sourceKey: String,
  title: String,
  url: Option[String],
  chunkIndex: Int,
  content: String,
  contentHash: String,
  embedding: Option[Array[Float]]
)

final case class ScoredChunk(chunk: KnowledgeChunk, score: Double)

/** A source cited under an answer. */
final case class SourceRef(title: String, url: Option[String], sourceType: String)

final case class IndexReport(documents: Int, chunks: Int, embedded: Int, reusedEmbeddings: Int, embeddingModel: Option[String], error: Option[String])

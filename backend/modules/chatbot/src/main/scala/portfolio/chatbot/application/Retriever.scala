package portfolio.chatbot.application

import java.util.concurrent.atomic.AtomicReference

import portfolio.chatbot.domain.*

/**
 * Hybrid retrieval: cosine similarity over Ollama embeddings plus PostgreSQL full-text search,
 * merged with Reciprocal Rank Fusion. Either half works alone when the other is unavailable.
 */
final class Retriever(store: KnowledgeStore, embedder: Option[EmbeddingModel]):
  private val cache = AtomicReference[List[KnowledgeChunk]](Nil)

  /** Called after each re-index so similarity search works from memory (the corpus is small). */
  def refresh(): Unit = cache.set(store.all())

  def search(query: String, k: Int = 6): List[ScoredChunk] =
    val chunks = { if cache.get.isEmpty then refresh(); cache.get }
    val vectorHits: List[ScoredChunk] = embedder.filter(_ => chunks.exists(_.embedding.isDefined)) match
      case None => Nil
      case Some(model) =>
        model.embed(List(query)).toOption.flatMap(_.headOption).fold(Nil) { q =>
          chunks.flatMap(c => c.embedding.map(e => ScoredChunk(c, Retriever.cosine(q, e))))
            .filter(_.score >= 0.35).sortBy(-_.score).take(k * 2)
        }
    val textHits = store.fullTextSearch(query, k * 2)
    Retriever.fuse(List(vectorHits, textHits), k)

  def bySourceType(sourceType: String): List[KnowledgeChunk] =
    { if cache.get.isEmpty then refresh(); cache.get }.filter(_.sourceType == sourceType)

object Retriever:
  def cosine(a: Array[Float], b: Array[Float]): Double =
    if a.length != b.length then 0.0
    else
      var dot = 0.0; var na = 0.0; var nb = 0.0; var i = 0
      while i < a.length do
        dot += a(i) * b(i); na += a(i) * a(i); nb += b(i) * b(i); i += 1
      if na == 0 || nb == 0 then 0.0 else dot / (math.sqrt(na) * math.sqrt(nb))

  /** Reciprocal Rank Fusion (k = 60): robust to the two lists having scores on different scales. */
  def fuse(lists: List[List[ScoredChunk]], k: Int): List[ScoredChunk] =
    val scores = scala.collection.mutable.LinkedHashMap.empty[(String, String, Int), (KnowledgeChunk, Double)]
    lists.foreach(_.zipWithIndex.foreach { case (sc, rank) =>
      val key = (sc.chunk.sourceType, sc.chunk.sourceKey, sc.chunk.chunkIndex)
      val prev = scores.get(key).map(_._2).getOrElse(0.0)
      scores(key) = sc.chunk -> (prev + 1.0 / (60 + rank + 1))
    })
    scores.values.toList.sortBy(-_._2).take(k).map { case (c, s) => ScoredChunk(c, s) }

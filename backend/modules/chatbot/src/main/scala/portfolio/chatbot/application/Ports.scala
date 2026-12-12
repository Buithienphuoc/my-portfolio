package portfolio.chatbot.application

import java.util.UUID

import portfolio.chatbot.domain.*
import portfolio.core.Result

// ============================== inbound ports ====================================================

trait AskAssistant:
  def ask(sessionId: Option[UUID], question: String, clientIpHash: String): Result[ChatAnswer]
  def history(sessionId: UUID): List[ChatTurn]

trait ManageKnowledge:
  def reindex(): IndexReport
  def status(): KnowledgeStatus

final case class KnowledgeStatus(chunks: Int, embeddedChunks: Int, chatModel: String, embeddingModel: String, modelReachable: Boolean)

// ============================== outbound ports ===================================================

/** Everything the assistant should know. Bootstrap implements it with the other modules' query services. */
trait KnowledgeSource:
  def documents(): List[KnowledgeDocument]

trait KnowledgeStore:
  def all(): List[KnowledgeChunk]
  def replaceAll(chunks: List[KnowledgeChunk], embeddingModel: Option[String]): Unit
  def fullTextSearch(query: String, limit: Int): List[ScoredChunk]
  def counts(): (Int, Int)

trait ChatHistory:
  def ensureSession(id: UUID, clientIpHash: String): Unit
  def recent(id: UUID, limit: Int): List[ChatTurn]
  def append(id: UUID, role: ChatRole, content: String, sources: List[SourceRef], trace: List[String], latencyMs: Option[Long]): Unit

/** A chat model (implemented with LangChain4j + Ollama). Left = the model could not be reached. */
trait LanguageModel:
  def name: String
  def chat(messages: List[LlmMessage]): Either[String, String]
  def reachable(): Boolean

/** An embedding model (implemented with LangChain4j + Ollama). */
trait EmbeddingModel:
  def name: String
  def embed(texts: List[String]): Either[String, List[Array[Float]]]

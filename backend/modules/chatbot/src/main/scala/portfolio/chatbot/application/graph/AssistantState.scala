package portfolio.chatbot.application.graph

import scala.jdk.CollectionConverters.*

import org.bsc.langgraph4j.state.{AgentState, Channel, Channels}
import portfolio.chatbot.domain.*

/**
 * State flowing through the LangGraph4j graph. LangGraph4j keeps state as Map[String, Object] and
 * copies it with Java serialization between nodes, so every value is a JDK type (String, Boolean,
 * java.util.List/Map of strings): those deserialize under any class loader (sbt test layers, Play dev
 * mode). This class converts them to and from typed domain values.
 */
final class AssistantState(data: java.util.Map[String, Object]) extends AgentState(data):
  import AssistantState.*
  private def opt[A](key: String): Option[A] = value[Object](key).map(_.asInstanceOf[A]).map(Option(_)).orElse(None)

  def question: String         = opt[String](Question).getOrElse("")
  def history: List[ChatTurn]  = records(History).map(m => ChatTurn(ChatRole.valueOf(m("role")), m("content")))
  def searchQuery: String      = opt[String](SearchQuery).filter(_.nonEmpty).getOrElse(question)
  def intent: String           = opt[String](Intent).getOrElse("")
  def chunks: List[ScoredChunk] = records(Chunks).map(decodeChunk)
  def reply: String            = opt[String](Reply).getOrElse("")
  def blocked: Boolean         = opt[java.lang.Boolean](Blocked).exists(_.booleanValue)
  def modelUsed: Option[String] = opt[String](ModelUsed)
  def trace: List[String]      = value[java.util.List[String]](Trace).map(_.asScala.toList).orElse(Nil)

  private def records(key: String): List[Map[String, String]] =
    opt[java.util.List[java.util.Map[String, String]]](key).map(_.asScala.toList.map(_.asScala.toMap)).getOrElse(Nil)

object AssistantState:
  val Question    = "question"
  val History     = "history"
  val SearchQuery = "searchQuery"
  val Intent      = "intent"
  val Chunks      = "chunks"
  val Reply       = "reply"
  val Blocked     = "blocked"
  val ModelUsed   = "modelUsed"
  val Trace       = "trace"

  /** `trace` is an appender channel: every node adds its name. Other keys are overwritten. */
  val channels: java.util.Map[String, Channel[?]] =
    Map[String, Channel[?]](Trace -> Channels.appender[String](() => java.util.ArrayList[String]())).asJava

  private def record(kv: (String, String)*): java.util.Map[String, String] =
    val m = java.util.HashMap[String, String](); kv.foreach((k, v) => m.put(k, v)); m

  def encodeHistory(turns: List[ChatTurn]): java.util.List[java.util.Map[String, String]] =
    java.util.ArrayList(turns.map(t => record("role" -> t.role.toString, "content" -> t.content)).asJava)

  def encodeChunks(chunks: List[ScoredChunk]): java.util.List[java.util.Map[String, String]] =
    java.util.ArrayList(chunks.map { sc =>
      val c = sc.chunk
      record("id" -> c.id.toString, "type" -> c.sourceType, "key" -> c.sourceKey, "title" -> c.title, "url" -> c.url.getOrElse(""),
        "index" -> c.chunkIndex.toString, "content" -> c.content, "hash" -> c.contentHash, "score" -> sc.score.toString)
    }.asJava)

  private def decodeChunk(m: Map[String, String]): ScoredChunk =
    ScoredChunk(KnowledgeChunk(m("id").toLong, m("type"), m("key"), m("title"), Option(m("url")).filter(_.nonEmpty),
      m("index").toInt, m("content"), m("hash"), None), m("score").toDouble)

  def out(kv: (String, Any)*): java.util.Map[String, Object] =
    val m = java.util.HashMap[String, Object]()
    kv.foreach {
      case (k, b: Boolean) => m.put(k, java.lang.Boolean.valueOf(b))
      case (k, v)          => m.put(k, v.asInstanceOf[Object])
    }
    m

  def step(name: String): (String, Any) = Trace -> java.util.List.of(name)

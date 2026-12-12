package portfolio.chatbot.adapter.langchain

import java.net.URI
import java.net.http.{HttpClient, HttpRequest, HttpResponse}
import java.time.Duration

import scala.jdk.CollectionConverters.*
import scala.util.Try
import scala.util.control.NonFatal

import dev.langchain4j.data.message.{AiMessage, ChatMessage, SystemMessage, UserMessage}
import dev.langchain4j.data.segment.TextSegment
import dev.langchain4j.model.ollama.{OllamaChatModel, OllamaEmbeddingModel as LcOllamaEmbedding}
import portfolio.chatbot.application.{EmbeddingModel, LanguageModel}
import portfolio.chatbot.domain.*

/** Outbound adapter: the `LanguageModel` port implemented with LangChain4j's Ollama chat model. */
final class OllamaLanguageModel(baseUrl: String, model: String, temperature: Double, timeout: Duration) extends LanguageModel:
  private val lc = OllamaChatModel.builder()
    .baseUrl(baseUrl)
    .modelName(model)
    .temperature(temperature)
    .timeout(timeout)
    .build()

  private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build()

  def name: String = model

  def chat(messages: List[LlmMessage]): Either[String, String] =
    val lcMessages: List[ChatMessage] = messages.map {
      case LlmMessage(LlmRole.System, c)    => SystemMessage.from(c)
      case LlmMessage(LlmRole.User, c)      => UserMessage.from(c)
      case LlmMessage(LlmRole.Assistant, c) => AiMessage.from(c)
    }
    try Right(lc.chat(lcMessages.asJava).aiMessage().text())
    catch case NonFatal(e) => Left(Option(e.getMessage).getOrElse(e.getClass.getSimpleName))

  def reachable(): Boolean =
    Try(http.send(HttpRequest.newBuilder(URI(baseUrl.stripSuffix("/") + "/api/tags")).timeout(Duration.ofSeconds(3)).GET().build(),
      HttpResponse.BodyHandlers.discarding()).statusCode() == 200).getOrElse(false)

/** Outbound adapter: the `EmbeddingModel` port implemented with LangChain4j's Ollama embedding model. */
final class OllamaEmbedder(baseUrl: String, model: String, timeout: Duration) extends EmbeddingModel:
  private val lc = LcOllamaEmbedding.builder().baseUrl(baseUrl).modelName(model).timeout(timeout).build()

  def name: String = model

  def embed(texts: List[String]): Either[String, List[Array[Float]]] =
    try Right(lc.embedAll(texts.map(TextSegment.from).asJava).content().asScala.toList.map(_.vector()))
    catch case NonFatal(e) => Left(Option(e.getMessage).getOrElse(e.getClass.getSimpleName))

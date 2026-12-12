package portfolio.chatbot.domain

import java.util.UUID

enum ChatRole:
  case USER, ASSISTANT

final case class ChatTurn(role: ChatRole, content: String)

final case class ChatAnswer(
  sessionId: UUID,
  answer: String,
  sources: List[SourceRef],
  trace: List[String],
  model: Option[String],
  latencyMs: Long
)

/** A message for the language model port, independent of any LLM library. */
enum LlmRole:
  case System, User, Assistant

final case class LlmMessage(role: LlmRole, content: String)

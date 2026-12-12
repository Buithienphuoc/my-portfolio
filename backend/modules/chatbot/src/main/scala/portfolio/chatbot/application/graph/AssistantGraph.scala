package portfolio.chatbot.application.graph

import scala.jdk.CollectionConverters.*

import org.bsc.langgraph4j.{CompiledGraph, StateGraph}
import org.bsc.langgraph4j.GraphDefinition.{END, START}
import org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async
import org.bsc.langgraph4j.action.AsyncNodeAction.node_async
import portfolio.chatbot.application.*
import portfolio.chatbot.application.graph.AssistantState.*
import portfolio.chatbot.domain.*

/**
 * The assistant's workflow, built with LangGraph4j. The graph only talks to ports (LanguageModel,
 * Retriever), never to Ollama or PostgreSQL directly.
 *
 *   START → guard ─(blocked)→ END
 *              └→ route ─(smalltalk)→ smalltalk → END
 *                    └─(about_owner)→ rewrite → retrieve ─(nothing found)→ no_context → END
 *                                                    └→ answer → END
 */
final class AssistantGraph(llm: LanguageModel, retriever: Retriever, ownerName: () => String):

  // ------------------------------------------------------------------------------------------- nodes

  private val MaxQuestion = 1000

  private def guard(s: AssistantState) =
    val q = s.question.trim
    if q.isEmpty then out(Blocked -> true, Reply -> "Please type a question.", step("guard"))
    else if q.length > MaxQuestion then out(Blocked -> true, Reply -> s"Please keep questions under $MaxQuestion characters.", step("guard"))
    else out(Question -> q, Blocked -> false, step("guard"))

  private val Greeting = """(?iu)^\s*(hi|hello|hey|yo|chào|xin chào|chao|hế lô|helo|good (morning|afternoon|evening)|thanks?|thank you|cảm ơn|cám ơn|ok|okay|bye|tạm biệt)[\s!.?,]*(bạn|you|there|bot)?[\s!.?]*$""".r

  private def route(s: AssistantState) =
    val intent = if Greeting.matches(s.question) then "smalltalk" else "about_owner"
    out(Intent -> intent, step("route"))

  /** Turns a follow-up ("what about his thesis?") or a Vietnamese question into a standalone English search query. */
  private def rewrite(s: AssistantState) =
    val recent = s.history.takeRight(4).map(t => s"${t.role.toString.toLowerCase}: ${t.content.take(300)}").mkString("\n")
    val prompt = List(
      LlmMessage(LlmRole.System,
        "You rewrite a visitor's question into ONE short standalone English search query for a knowledge base about " +
          s"${ownerName()}'s CV, projects and blog. Resolve pronouns using the conversation. Output only the query, no quotes."),
      LlmMessage(LlmRole.User, s"Conversation:\n$recent\n\nQuestion: ${s.question}\n\nSearch query:"))
    val query = llm.chat(prompt).toOption.map(_.linesIterator.nextOption.getOrElse("").trim.stripPrefix("\"").stripSuffix("\""))
      .filter(q => q.nonEmpty && q.length < 300).getOrElse(s.question)
    out(SearchQuery -> query, step("rewrite"))

  private def retrieve(s: AssistantState) =
    val queries = (s.searchQuery :: s.question :: Nil).distinct
    val hits = Retriever.fuse(queries.map(q => retriever.search(q, 6)), 6)
    // The owner's overview is always useful context ("who is he?", "where does he work?").
    val overview = retriever.bySourceType("profile").take(1).map(ScoredChunk(_, 0.0))
    val merged = (hits ++ overview).distinctBy(c => (c.chunk.sourceType, c.chunk.sourceKey, c.chunk.chunkIndex))
    out(Chunks -> encodeChunks(merged), step("retrieve"))

  private def systemPrompt(context: String) =
    s"""You are the AI assistant on the portfolio website of ${ownerName()}.
       |Answer visitors' questions about ${ownerName()} using ONLY the context below, taken from the website's database.
       |Rules:
       |- Reply in the same language as the visitor's question (Vietnamese or English).
       |- Be concise and friendly: 2–6 sentences, or a short bullet list.
       |- If the context does not contain the answer, say you don't know and suggest leaving a message in the Mailbox page.
       |- Never invent facts, dates, numbers or links. Refer to ${ownerName()} in the third person.
       |
       |CONTEXT:
       |$context""".stripMargin

  private def answer(s: AssistantState) =
    val context = s.chunks.zipWithIndex.map { case (c, i) => s"[${i + 1}] (${c.chunk.sourceType}) ${c.chunk.content}" }.mkString("\n\n")
    val messages = LlmMessage(LlmRole.System, systemPrompt(context)) ::
      s.history.takeRight(6).map(t => LlmMessage(if t.role == ChatRole.USER then LlmRole.User else LlmRole.Assistant, t.content)) :::
      List(LlmMessage(LlmRole.User, s.question))
    llm.chat(messages) match
      case Right(text) if text.trim.nonEmpty => out(Reply -> text.trim, ModelUsed -> llm.name, step("answer"))
      case _ =>
        // The model is offline: still help with the best matching passages.
        val excerpts = s.chunks.filter(_.chunk.sourceType != "profile").take(2).map(c => "• " + c.chunk.content.take(320).trim + "…")
        val text = ("My AI model is offline right now, but here is what I found on this site:" :: excerpts).mkString("\n\n")
        out(Reply -> text, step("answer_fallback"))

  private def noContext(s: AssistantState) =
    out(Reply -> s"I couldn't find anything about that on this site. You can ask about ${ownerName()}'s experience, education, skills or projects, or leave a message in the Mailbox.",
      step("no_context"))

  private def smalltalk(s: AssistantState) =
    val messages = List(
      LlmMessage(LlmRole.System,
        s"You are the friendly assistant on ${ownerName()}'s portfolio website. Reply in one or two sentences, in the visitor's language, " +
          s"and invite them to ask about ${ownerName()}'s experience, projects or studies."),
      LlmMessage(LlmRole.User, s.question))
    val text = llm.chat(messages).toOption.filter(_.trim.nonEmpty).map(_.trim)
      .getOrElse(s"Hello! I'm ${ownerName()}'s assistant. Ask me about his experience, projects or studies.")
    out(Reply -> text, ModelUsed -> llm.name, step("smalltalk"))

  // ------------------------------------------------------------------------------------------- graph

  private def node(f: AssistantState => java.util.Map[String, Object]) = node_async[AssistantState](s => f(s))

  def definition: StateGraph[AssistantState] =
    StateGraph[AssistantState](AssistantState.channels, (m: java.util.Map[String, Object]) => AssistantState(m))
      .addNode("guard", node(guard))
      .addNode("route", node(route))
      .addNode("smalltalk", node(smalltalk))
      .addNode("rewrite", node(rewrite))
      .addNode("retrieve", node(retrieve))
      .addNode("answer", node(answer))
      .addNode("no_context", node(noContext))
      .addEdge(START, "guard")
      .addConditionalEdges("guard", edge_async[AssistantState](s => if s.blocked then "blocked" else "ok"),
        Map("blocked" -> END, "ok" -> "route").asJava)
      .addConditionalEdges("route", edge_async[AssistantState](_.intent),
        Map("smalltalk" -> "smalltalk", "about_owner" -> "rewrite").asJava)
      .addEdge("rewrite", "retrieve")
      .addConditionalEdges("retrieve", edge_async[AssistantState](s => if s.chunks.isEmpty then "empty" else "found"),
        Map("empty" -> "no_context", "found" -> "answer").asJava)
      .addEdge("smalltalk", END)
      .addEdge("answer", END)
      .addEdge("no_context", END)

  val compiled: CompiledGraph[AssistantState] = definition.compile()

  /** Runs one turn and returns the final state. */
  def run(question: String, history: List[ChatTurn]): AssistantState =
    compiled.invoke(Map[String, Object](Question -> question, History -> encodeHistory(history)).asJava)
      .orElseThrow(() => IllegalStateException("graph produced no state"))

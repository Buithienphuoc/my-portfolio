package portfolio.chatbot

import portfolio.chatbot.application.*
import portfolio.chatbot.application.graph.AssistantGraph
import portfolio.chatbot.domain.*

/** Runs the real LangGraph4j graph with in-memory fakes for every outbound port. */
class AssistantGraphSuite extends munit.FunSuite:

  final class FakeStore(var chunks: List[KnowledgeChunk] = Nil) extends KnowledgeStore:
    def all() = chunks
    def replaceAll(cs: List[KnowledgeChunk], m: Option[String]) = chunks = cs.zipWithIndex.map((c, i) => c.copy(id = i + 1L))
    def fullTextSearch(q: String, limit: Int) =
      val words = q.toLowerCase.split("\\W+").filter(_.length > 2).toSet
      chunks.map(c => ScoredChunk(c, words.count(c.content.toLowerCase.contains).toDouble)).filter(_.score > 0).sortBy(-_.score).take(limit)
    def counts() = (chunks.size, chunks.count(_.embedding.isDefined))

  final class FakeLlm(online: Boolean = true) extends LanguageModel:
    var calls = List.empty[List[LlmMessage]]
    def name = "fake"
    def reachable() = online
    def chat(messages: List[LlmMessage]) =
      calls = calls :+ messages
      if !online then Left("offline")
      else if messages.head.content.contains("rewrite") then Right("thesis research")
      else Right("ANSWER")

  val docs = List(
    KnowledgeDocument("profile", "owner", "About Phuoc", Some("/"), "Phuoc is a Java engineer at Bosch."),
    KnowledgeDocument("project", "mahilo", "Project: Mahilo", Some("/projects/mahilo"), "Mahilo is the minor thesis research: a multi-agent framework."),
    KnowledgeDocument("project", "cpp", "Project: C++", Some("/projects/cpp"), "Learning C++ exercises.")
  )

  def setup(online: Boolean = true) =
    val store = FakeStore()
    KnowledgeIndexer(() => docs, store, None).reindex()
    val retriever = Retriever(store, None)
    val llm = FakeLlm(online)
    (AssistantGraph(llm, retriever, () => "Phuoc"), llm)

  test("a question goes guard → route → rewrite → retrieve → answer, with the matching project in context") {
    val (graph, llm) = setup()
    val s = graph.run("What was the thesis about?", Nil)
    assertEquals(s.trace, List("guard", "route", "rewrite", "retrieve", "answer"))
    assertEquals(s.reply, "ANSWER")
    assert(s.chunks.exists(_.chunk.sourceKey == "mahilo"))
    assert(llm.calls.last.head.content.contains("Mahilo is the minor thesis"))
  }

  test("greetings take the small-talk branch") {
    val (graph, _) = setup()
    assertEquals(graph.run("Xin chào!", Nil).trace, List("guard", "route", "smalltalk"))
  }

  test("empty input is blocked by the guard") {
    val (graph, _) = setup()
    val s = graph.run("   ", Nil)
    assert(s.blocked)
    assertEquals(s.trace, List("guard"))
  }

  test("when the model is offline the answer falls back to the retrieved passages") {
    val (graph, _) = setup(online = false)
    val s = graph.run("Tell me about the thesis research", Nil)
    assertEquals(s.trace.last, "answer_fallback")
    assert(s.reply.contains("Mahilo"))
  }

  test("chunker keeps short text whole and splits long text") {
    assertEquals(Chunker.split("a\n\nb"), List("a\n\nb"))
    assert(Chunker.split(("word " * 400 + "\n\n") * 3, maxChars = 1200).size >= 3)
  }

  test("reciprocal rank fusion rewards chunks found by both searches") {
    val c = (k: String) => KnowledgeChunk(0, "t", k, k, None, 0, k, k, None)
    val fused = Retriever.fuse(List(List(ScoredChunk(c("a"), 1), ScoredChunk(c("b"), .9)), List(ScoredChunk(c("b"), 5))), 2)
    assertEquals(fused.head.chunk.sourceKey, "b")
  }

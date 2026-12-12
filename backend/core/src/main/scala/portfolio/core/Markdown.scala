package portfolio.core

/** Turns Markdown into plain text, for search indexing and the chatbot's knowledge base. */
object Markdown:
  def toPlainText(md: String): String =
    md.replaceAll("""!\[[^\]]*\]\([^)]*\)""", "")          // images
      .replaceAll("""\[([^\]]+)\]\([^)]*\)""", "$1")       // links -> text
      .replaceAll("""(?m)^#{1,6}\s*""", "")                // headings
      .replaceAll("""(\*\*|__|\*|_|`)""", "")               // emphasis, code
      .replaceAll("""(?m)^\s*[-*+]\s+""", "- ")            // bullets
      .replaceAll("""\\([*_\\])""", "$1")
      .replaceAll("""[ \t]+""", " ")
      .trim

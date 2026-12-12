package portfolio.chatbot.application

/** Splits text on paragraph boundaries into chunks of at most `maxChars`, carrying a small overlap. */
object Chunker:
  def split(text: String, maxChars: Int = 1200, overlap: Int = 150): List[String] =
    val paragraphs = text.split("\n\\s*\n").map(_.trim).filter(_.nonEmpty).toList
    val pieces = paragraphs.flatMap(p => if p.length <= maxChars then List(p) else hardSplit(p, maxChars))
    val out = List.newBuilder[String]
    var current = ""
    pieces.foreach { p =>
      if current.isEmpty then current = p
      else if current.length + 2 + p.length <= maxChars then current = current + "\n\n" + p
      else
        out += current
        val tail = current.takeRight(overlap)
        val cut = tail.indexOf(' ')
        current = (if cut >= 0 then tail.drop(cut + 1) + " … " else "") + p
    }
    if current.nonEmpty then out += current
    out.result()

  private def hardSplit(p: String, maxChars: Int): List[String] =
    val sentences = p.split("(?<=[.!?])\\s+").toList
    sentences.foldLeft(List.empty[String]) {
      case (Nil, s) => List(s.take(maxChars))
      case (h :: t, s) if h.length + 1 + s.length <= maxChars => (h + " " + s) :: t
      case (acc, s) => s.take(maxChars) :: acc
    }.reverse

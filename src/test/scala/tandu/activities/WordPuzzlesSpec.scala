package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.Lang

import scala.util.Random

class WordPuzzlesSpec extends AnyFunSuite:
  import WordPuzzles.*

  private val settings =
    for lang <- Lang.values.toList; len <- WordLength.values.toList; caps <- List(false, true) yield (lang, len, caps)

  private def within(w: String, r: (Int, Int)): Boolean = w.length >= r._1 && w.length <= r._2

  /** The cased word of the bank entry with this emoji. */
  private def wordOf(lang: Lang, emoji: String, caps: Boolean): Option[String] =
    WordBuilderBank.entriesFor(lang).find(_.emoji == emoji).map(e => cased(e.word, caps))

  test("spell it: the letters hold the word plus the extra letters, not in word order") {
    for (lang, len, caps) <- settings; seed <- 1 to 30 do
      val rng = new Random(seed)
      val ss = spells(10, len, caps, new WordPicker(lang, rng))
      val _ = assert(ss.size == 10)
      for s <- ss do
        val clue = s"$lang $len $caps $seed ${s.word}"
        val _ = assert(s.word == cased(s.entry.word, caps) && within(s.word, len.answer), clue)
        val extras = s.letters.diff(s.word.toVector)
        val _ = assert(s.word.toVector.diff(s.letters).isEmpty && extras.size == len.extra, clue)
        // An extra letter is never a letter of the word in the other case (Hund + h).
        val _ = assert(extras.forall(c => !s.word.toLowerCase.contains(c.toLower)), clue)
        val _ = assert(extras.forall(c => if caps then c.isUpper else c.isLower), clue)
        // The word never stands in the tiles as a run (Z N B U C H).
        assert(!s.letters.mkString.contains(s.word), clue)
  }

  test("missing letters: 1 to 3 empty boxes, never all; the hint holds exactly the hidden letters") {
    for (lang, len, caps) <- settings; seed <- 1 to 30 do
      val rng = new Random(seed)
      val ms = missings(12, len, caps, new WordPicker(lang, rng))
      val _ = assert(ms.size == 12)
      for m <- ms do
        val clue = s"$lang $len $caps $seed ${m.word}"
        val _ = assert(m.word == cased(m.entry.word, caps) && within(m.word, len.answer), clue)
        val _ = assert(m.hidden.size == math.min(len.blanks, m.word.length - 1), clue)
        val _ = assert(m.hidden.forall(i => i >= 0 && i < m.word.length), clue)
        assert(m.hint.sorted == m.hidden.toVector.map(m.word(_)).sorted, clue)
  }

  test("read and circle: 3 different pictures, the word's picture once") {
    for (lang, len, caps) <- settings; seed <- 1 to 30 do
      val rng = new Random(seed)
      val rs = reads(11, len, caps, new WordPicker(lang, rng))
      val _ = assert(rs.size == 11)
      for r <- rs do
        val clue = s"$lang $len $caps $seed ${r.word}"
        val _ = assert(r.pictures.size == 3 && r.pictures.distinct.size == 3, clue)
        val _ = assert(within(r.word, len.answer), clue)
        assert(wordOf(lang, r.pictures(r.answer), caps).contains(r.word), clue)
  }

  test("match: each word has its picture once") {
    for (lang, len, caps) <- settings; seed <- 1 to 30 do
      val rng = new Random(seed)
      val m = matchUp(7, len, caps, new WordPicker(lang, rng))
      val clue = s"$lang $len $caps $seed"
      val _ = assert(m.words.size == 7 && m.pictures.distinct.size == 7, clue)
      val _ = assert(m.pictureOf.sorted == (0 until 7).toVector, clue)
      assert(m.words.indices.forall(i => wordOf(lang, m.pictures(m.pictureOf(i)), caps).contains(m.words(i))), clue)
  }

  test("secret word: the first letters of the pictures spell the word; no picture is the word") {
    for (lang, len, caps) <- settings; seed <- 1 to 30 do
      val rng = new Random(seed)
      val ss = secrets(5, len, caps, new WordPicker(lang, rng))
      val _ = assert(ss.size == 5)
      for s <- ss do
        val clue = s"$lang $len $caps $seed ${s.word}"
        val _ = assert(within(s.word, len.secret), clue)
        val _ = assert(s.clues.map(_.word.head.toLower).mkString == s.word.toLowerCase, clue)
        val _ = assert(s.clues.forall(_.word.toLowerCase != s.word.toLowerCase), clue)
        // A clue sounds like its first letter: no silent h, no sh, ch, ei...
        assert(s.clues.forall(e => !soundsOther(lang)(e.word.toLowerCase)), s"$clue ${s.clues.map(_.word)}")
  }

  /** Clue words whose first sound is not their first letter (tests' own list). */
  private def soundsOther(lang: Lang)(w: String): Boolean =
    val starts = lang match
      case Lang.En => List("sh", "ch", "th", "ph", "wh", "kn", "wr")
      case Lang.Pl => List("ch", "cz", "sz", "rz", "dz")
      case Lang.Es => List("h", "ch", "ll", "qu")
      case Lang.Fr => List("h", "ch", "ph", "qu", "au", "ou", "oi", "ai", "ei", "eu")
      case Lang.De => List("sch", "st", "sp", "ch", "ei", "eu", "au", "ph", "qu")
    starts.exists(w.startsWith)

  private def checkCrossword(c: Crossword, len: WordLength, min: Int, clue: String): Unit =
    val cells = c.cells
    val _ = assert(c.words.size >= min, clue)
    val _ = assert(cells.keys.forall((x, y) => x >= 0 && y >= 0 && x < c.width && y < c.height), clue)
    def at(w: Placed, i: Int) = if w.across then (w.x + i, w.y) else (w.x, w.y + i)
    for w <- c.words do
      val _ = assert(w.word == w.entry.word.toUpperCase && within(w.word, len.cross), s"$clue ${w.word}")
      val _ = assert(w.word.indices.map(i => cells(at(w, i))).mkString == w.word, s"$clue ${w.word}")
      val mine = w.word.indices.map(at(w, _)).toSet
      assert(c.words.exists(o => o != w && o.word.indices.map(at(o, _)).exists(mine)), s"$clue ${w.word} crosses nothing")
    // Every run of two or more letters is a placed word.
    def runs(across: Boolean): Set[(Int, Int, String)] =
      val (outer, inner) = if across then (c.height, c.width) else (c.width, c.height)
      (for o <- 0 until outer yield
        val line = (0 until inner).map(i => cells.get(if across then (i, o) else (o, i)))
        var found = List.empty[(Int, Int, String)]
        var i = 0
        while i < inner do
          if line(i).isDefined then
            val start = i
            while i < inner && line(i).isDefined do i += 1
            if i - start >= 2 then
              val word = line.slice(start, i).flatten.mkString
              found ::= (if across then (start, o, word) else (o, start, word))
          else i += 1
        found).flatten.toSet
    val _ = assert(runs(true) == c.words.filter(_.across).map(w => (w.x, w.y, w.word)).toSet, clue)
    val _ = assert(runs(false) == c.words.filterNot(_.across).map(w => (w.x, w.y, w.word)).toSet, clue)
    // Numbers in reading order of the start cells.
    val starts = c.words.map(w => (w.y, w.x)).distinct.sorted
    val _ = assert(c.words.forall(w => w.number == starts.indexOf((w.y, w.x)) + 1), clue)

  test("picture crossword: connected, reads back, no unplanned runs, numbered in reading order") {
    for lang <- Lang.values; len <- WordLength.values; seed <- 1 to 30; (n, min, size) <- List((8, 6, (12, 15)), (5, 4, (10, 10))) do
      val rng = new Random(seed)
      val c = crossword(n, len, new WordPicker(lang, rng), size)
      val clue = s"$lang $len $seed $n"
      checkCrossword(c, len, min, clue)
      // Small enough that the cells stay big enough to write in.
      assert(c.width <= size._1 && c.height <= size._2, s"$clue ${c.width}x${c.height}")
  }

  test("one page: a shared picker does not repeat words") {
    for seed <- 1 to 30 do
      val rng = new Random(seed)
      val p = new WordPicker(Lang.En, rng)
      val words = spells(10, WordLength.Medium, false, p).map(_.word) ++ reads(11, WordLength.Medium, false, p).map(_.word)
      assert(words.distinct.size == words.size, seed)
  }

  test("each generator makes a full page in < 50 ms") {
    for lang <- Lang.values; len <- WordLength.values do
      def time(f: WordPicker => Any): Double =
        val _ = f(new WordPicker(lang, new Random(1))) // warm up
        val t0 = System.nanoTime()
        val _ = f(new WordPicker(lang, new Random(2)))
        (System.nanoTime() - t0) / 1e6
      val ms = List(
        time(p => spells(10, len, false, p)), time(p => missings(12, len, false, p)),
        time(p => reads(11, len, false, p)), time(p => matchUp(7, len, false, p)),
        time(p => secrets(5, len, false, p)), time(p => crossword(8, len, p, (12, 15))))
      assert(ms.forall(_ < 50), s"$lang $len $ms")
  }

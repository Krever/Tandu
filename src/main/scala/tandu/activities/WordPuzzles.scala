package tandu.activities

import tandu.i18n.Lang
import WordBuilderBank.Entry

import scala.collection.mutable
import scala.util.Random

/** The puzzle generators of the Word Builder print sheet. Each puzzle
  * checks itself: the tests show that the check holds for every language,
  * word length and case. */
object WordPuzzles:

  /** The word length level of a sheet: the letters of the answer words of
    * each type, the extra letters of Spell it and the empty boxes of
    * Missing letters. */
  enum WordLength(val answer: (Int, Int), val secret: (Int, Int), val cross: (Int, Int), val extra: Int, val blanks: Int):
    case Short  extends WordLength((3, 4), (3, 4), (3, 5), 0, 1)
    case Medium extends WordLength((4, 6), (4, 5), (4, 6), 2, 2)
    case Long   extends WordLength((5, 9), (5, 6), (5, 7), 3, 3)

  /** The word as printed: all capitals, or as the bank writes it. */
  def cased(word: String, caps: Boolean): String = if caps then word.toUpperCase else word

  /** Gives the words and the random choices of one page. Words not yet
    * used on the page come first, so the puzzles of a page (also of a mixed
    * page) do not repeat words while the bank has others. */
  final class WordPicker(val lang: Lang, val rng: Random):
    val entries: Vector[Entry] = WordBuilderBank.entriesFor(lang)
    private val used = mutable.Set.empty[String]

    /** The words of the length range (all words when none fits), shuffled,
      * unused words first. */
    def order(len: (Int, Int)): Vector[Entry] =
      val (fresh, old) = rng.shuffle(WordBuilderBank.entriesInRange(lang, len._1, len._2)).partition(e => !used(e.word))
      fresh ++ old

    def use(es: Seq[Entry]): Unit = used ++= es.map(_.word)

    /** `n` words from `pool`, in its order (repeats only when the pool has
      * fewer than `n` words); they become used. */
    def take(n: Int, pool: Vector[Entry]): Vector[Entry] =
      val es = Iterator.continually(pool).flatten.take(n).toVector
      use(es)
      es

    /** `n` words of the length range. */
    def take(n: Int, len: (Int, Int)): Vector[Entry] = take(n, order(len))

  // ---------- spell it ----------

  final case class Spell(entry: Entry, word: String, letters: Vector[Char])

  /** A mixed order of `cs` (the word plus the extra letters) in which the
    * word does not stand as a run. When shuffles keep giving the word, the
    * first letter of the word moves to the end and the rest rotates (the
    * bank has no word of one repeated letter). */
  private def mixed(word: String, cs: Vector[Char], rng: Random): Vector[Char] =
    def shows(xs: Vector[Char]) = xs.mkString.contains(word)
    Iterator.continually(rng.shuffle(cs)).take(20).find(!shows(_)).getOrElse {
      val rest = cs.diff(word.take(1))
      (rest.tail :+ rest.head) :+ word.head
    }

  def spells(n: Int, len: WordLength, caps: Boolean, p: WordPicker): Vector[Spell] =
    // Letters whose upper case is one letter (not ß).
    val alphabet = HangmanBank.lettersFor(p.lang).filter(_.toString.toUpperCase.length == 1)
    p.take(n, len.answer).map { e =>
      val word = cased(e.word, caps)
      val lower = word.toLowerCase
      val extras = p.rng.shuffle(alphabet.filterNot(c => lower.contains(c.toLower))).take(len.extra)
        .map(c => if caps then c.toUpper else c.toLower)
      Spell(e, word, mixed(word, word.toVector ++ extras, p.rng))
    }

  // ---------- missing letters ----------

  final case class Missing(entry: Entry, word: String, hidden: Set[Int], hint: Vector[Char])

  def missings(n: Int, len: WordLength, caps: Boolean, p: WordPicker): Vector[Missing] =
    p.take(n, len.answer).map { e =>
      val word = cased(e.word, caps)
      val hidden = p.rng.shuffle(word.indices.toVector).take(math.min(len.blanks, word.length - 1)).toSet
      Missing(e, word, hidden, p.rng.shuffle(hidden.toVector.map(word(_))))
    }

  // ---------- read and circle ----------

  /** A word and 3 pictures; `pictures(answer)` is the picture of the word. */
  final case class Read(word: String, pictures: Vector[String], answer: Int)

  def reads(n: Int, len: WordLength, caps: Boolean, p: WordPicker): Vector[Read] =
    p.take(n, len.answer).map { e =>
      val others = p.rng.shuffle(p.entries.filter(_.emoji != e.emoji)).take(2).map(_.emoji)
      val pictures = p.rng.shuffle(e.emoji +: others)
      Read(cased(e.word, caps), pictures, pictures.indexOf(e.emoji))
    }

  // ---------- match ----------

  /** Words and their pictures in another order: `pictures(pictureOf(i))`
    * is the picture of `words(i)`. */
  final case class MatchUp(words: Vector[String], pictures: Vector[String], pictureOf: Vector[Int])

  def matchUp(n: Int, len: WordLength, caps: Boolean, p: WordPicker): MatchUp =
    val es = p.take(n, len.answer)
    val pictures = p.rng.shuffle(es.map(_.emoji))
    MatchUp(es.map(e => cased(e.word, caps)), pictures, es.map(e => pictures.indexOf(e.emoji)))

  // ---------- secret word ----------

  /** A hidden word: the first letters of the clue pictures spell it. */
  final case class Secret(word: String, clues: Vector[Entry])

  /** Word starts whose sound is not the first letter alone (a silent h, sh,
    * ch, ei...): such words are not clues, because a child writes the
    * first sound. */
  private def otherSound(lang: Lang): List[String] = lang match
    case Lang.En => List("sh", "ch", "th", "ph", "wh", "kn", "wr")
    case Lang.Pl => List("ch", "cz", "sz", "rz", "dz")
    case Lang.Es => List("h", "ch", "ll", "qu")
    case Lang.Fr => List("h", "ch", "ph", "qu", "au", "ou", "oi", "ai", "ei", "eu")
    case Lang.De => List("sch", "st", "sp", "ch", "ei", "eu", "au", "ph", "qu")

  def secrets(n: Int, len: WordLength, caps: Boolean, p: WordPicker): Vector[Secret] =
    val starts = otherSound(p.lang)
    val byLetter = p.entries.filter(e => !starts.exists(e.word.toLowerCase.startsWith)).groupBy(_.word.head.toLower)
    def starting(c: Char, not: Entry) = byLetter.getOrElse(c.toLower, Vector.empty).filter(_ != not)
    def qualifies(e: Entry) = e.word.forall(c => starting(c, e).nonEmpty)
    val inRange = p.order(len.secret).filter(qualifies)
    // Never fails: when no word of the range qualifies, the shortest words
    // that qualify are used.
    val pool = if inRange.nonEmpty then inRange else p.entries.filter(qualifies).sortBy(_.length)
    p.take(n, pool).map { e =>
      val clues = e.word.toVector.foldLeft(Vector.empty[Entry]) { (line, c) =>
        val options = starting(c, e)
        val fresh = options.filterNot(line.contains)
        val from = if fresh.nonEmpty then fresh else options
        line :+ from(p.rng.nextInt(from.size))
      }
      Secret(cased(e.word, caps), clues)
    }

  // ---------- picture crossword ----------

  /** A word of the crossword, in capitals, from its start cell (`x`, `y`). */
  final case class Placed(entry: Entry, word: String, x: Int, y: Int, across: Boolean, number: Int):
    def cells: IndexedSeq[(Int, Int)] = word.indices.map(i => if across then (x + i, y) else (x, y + i))

  final case class Crossword(width: Int, height: Int, words: Vector[Placed]):
    lazy val cells: Map[(Int, Int), Char] = words.flatMap(w => w.cells.zip(w.word)).toMap

  private val CrossStarts = 40

  /** Words placed one by one: a new word crosses a placed letter with the
    * same letter, has an empty cell before and after it, and touches no
    * other letter side by side. The grid stays inside `maxSize` cells, so
    * the cells stay big enough to write in. The best of some starts is
    * kept. */
  def crossword(n: Int, len: WordLength, p: WordPicker, maxSize: (Int, Int)): Crossword =
    final case class Cell(c: Char, across: Boolean, down: Boolean)
    def attempt(): Vector[Placed] =
      val grid = mutable.Map.empty[(Int, Int), Cell]
      val puts = mutable.ArrayBuffer.empty[Placed]
      var (minX, maxX, minY, maxY) = (0, 0, 0, 0)
      def place(pt: Placed): Unit =
        puts += pt
        for (k, c) <- pt.cells.zip(pt.word) do
          val old = grid.getOrElse(k, Cell(c, false, false))
          grid(k) = if pt.across then old.copy(across = true) else old.copy(down = true)
          minX = minX min k._1; maxX = maxX max k._1; minY = minY min k._2; maxY = maxY max k._2
      def small(word: String, x: Int, y: Int, across: Boolean): Boolean =
        val (ex, ey) = if across then (x + word.length - 1, y) else (x, y + word.length - 1)
        (maxX max ex) - (minX min x) < maxSize._1 && (maxY max ey) - (minY min y) < maxSize._2
      def fits(word: String, x: Int, y: Int, across: Boolean): Boolean =
        val (dx, dy) = if across then (1, 0) else (0, 1)
        !grid.contains((x - dx, y - dy)) && !grid.contains((x + dx * word.length, y + dy * word.length)) &&
        word.indices.forall { i =>
          val (cx, cy) = (x + dx * i, y + dy * i)
          grid.get((cx, cy)) match
            case Some(cell) => cell.c == word(i) && !(if across then cell.across else cell.down)
            case None       => !grid.contains((cx + dy, cy + dx)) && !grid.contains((cx - dy, cy - dx))
        } && word.indices.exists(i => grid.contains((x + dx * i, y + dy * i))) && small(word, x, y, across)
      val words = p.order(len.cross).distinctBy(_.word.toUpperCase)
      val first = words.head
      place(Placed(first, first.word.toUpperCase, 0, 0, true, 0))
      for e <- words.tail if puts.size < n do
        val word = e.word.toUpperCase
        val options =
          for
            ((gx, gy), cell) <- grid.toVector
            i <- word.indices if word(i) == cell.c
            across <- List(true, false)
            (x, y) = if across then (gx - i, gy) else (gx, gy - i)
            if fits(word, x, y, across)
          yield (x, y, across)
        if options.nonEmpty then
          val (x, y, across) = options(p.rng.nextInt(options.size))
          place(Placed(e, word, x, y, across, 0))
      puts.toVector
    val tries = Iterator.continually(attempt()).take(CrossStarts)
    var best = tries.next()
    while best.size < n && tries.hasNext do
      val t = tries.next()
      if t.size > best.size then best = t
    p.use(best.map(_.entry))
    // Move to cells from (0, 0) and number the start cells in reading order.
    val all = best.flatMap(_.cells)
    val (x0, y0) = (all.map(_._1).min, all.map(_._2).min)
    val moved = best.map(pt => pt.copy(x = pt.x - x0, y = pt.y - y0))
    val starts = moved.map(pt => (pt.y, pt.x)).distinct.sorted
    val placed = moved.map(pt => pt.copy(number = starts.indexOf((pt.y, pt.x)) + 1))
    Crossword(all.map(_._1).max - x0 + 1, all.map(_._2).max - y0 + 1, placed.sortBy(w => (w.number, !w.across)))

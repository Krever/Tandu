package tandu.ui

import scala.util.Random

/** The print code of a sheet: the seed of its pages as 4 characters of
  * Crockford base32 (0-9 and A-Z without I, L, O and U), thus 20 bits. The
  * code is in the link and on each printed page. The same code with the
  * same settings gives the same pages again.
  *
  * A code is an Int in [0, [[Count]]). Its seed for `Spec.pagesOf` is the
  * same number. */
object PrintCode:

  /** The number of the characters of a code. */
  val Length = 4

  private val Alphabet = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

  /** The number of the codes: 32^4. */
  val Count: Int = 1 << (5 * Length)

  /** A random code. */
  def random(): Int = Random.nextInt(Count)

  /** A random code that is not `old`, for "New game": the pages must
    * change. */
  def next(old: Int): Int = (old + 1 + Random.nextInt(Count - 1)) % Count

  /** The seed of the pages of `code`. */
  def seed(code: Int): Long = code.toLong

  /** The 4 characters of `code`. */
  def show(code: Int): String =
    val c = Math.floorMod(code, Count)
    (Length - 1 to 0 by -1).map(i => Alphabet((c >> (5 * i)) & 31)).mkString

  /** The code of typed text. Case does not matter, spaces and dashes are
    * ignored, and the characters that people mix up are read as Crockford
    * does: I and L as 1, O as 0. None when the text is not 4 code
    * characters. */
  def parse(text: String): Option[Int] =
    val chars = text.trim.toUpperCase.filterNot(c => c == ' ' || c == '-').map {
      case 'I' | 'L' => '1'
      case 'O'       => '0'
      case c         => c
    }
    if chars.length != Length then None
    else
      val digits = chars.map(Alphabet.indexOf(_))
      Option.when(digits.forall(_ >= 0))(digits.foldLeft(0)((acc, d) => (acc << 5) | d))

  /** The code of row `index` of a book with the book code `book`. Each
    * row gets another code, and the same book code always gives the same
    * row codes. */
  def ofRow(book: Int, index: Int): Int = mix(book.toLong * 1_000_003L + index)

  /** A code from any text (for example a book id and a row index): the
    * same text always gives the same code. */
  def ofText(text: String): Int = mix(text.hashCode.toLong)

  /** A 64-bit mix (SplitMix64), then 20 bits of it. */
  private def mix(x: Long): Int =
    var z = x + 0x9E3779B97F4A7C15L
    z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L
    z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL
    z = z ^ (z >>> 31)
    (z & (Count - 1)).toInt

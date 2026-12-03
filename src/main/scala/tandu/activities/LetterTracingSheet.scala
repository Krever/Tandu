package tandu.activities

import com.raquo.laminar.api.L.*
import tandu.AppState
import tandu.i18n.{Lang, Strings}
import tandu.ui.SheetBuilder
import tandu.ui.Components.s

import scala.scalajs.js

/** The printed Letter Tracing sheet: ruled rows that fill the page. Each
  * row has a dark model, then guide copies to trace, then space to write.
  * A "What to trace" field (like the pages box of a print dialog), a few
  * switches and presets set the recipe. */
object LetterTracingSheet:

  /** How much help a row gives: all copies grey, grey then faint then
    * empty, or one grey copy then empty. */
  enum Guide:
    case Trace, Fade, Write

  /** The rows in one column of a page. */
  enum Size(val rows: Int):
    case Big    extends Size(8)
    case Medium extends Size(11)
    case Small  extends Size(16)

  /** The recipe. `items` is the text of the "What to trace" field. */
  final case class SheetConfig(
      items: String,
      pairs: Boolean,
      words: Boolean,
      guide: Guide,
      size: Size,
      cols2: Boolean,
      random: Boolean
  )

  /** The longest field text and the longest word unit. */
  val MaxItems = 200
  val MaxWord = 12

  // ---------- the "What to trace" field ----------

  /** The capitals of the alphabet of each language, in its order. Accented
    * letters that are not letters of the alphabet (French é, Spanish á)
    * are not in it; they can be typed as single characters. */
  private def alphabet(lang: Lang): String =
    val az = ('A' to 'Z').mkString
    lang match
      case Lang.En | Lang.Fr => az
      case Lang.Es => az.patch(az.indexOf('N') + 1, "Ñ", 0)
      case Lang.De => az + "ÄÖÜ"
      case Lang.Pl => "AĄBCĆDEĘFGHIJKLŁMNŃOÓPRSŚTUWYZŹŻ"

  /** The ordered sets that ranges run in: the capitals and the small
    * letters of the language (German small letters end with ß, which has
    * no capital) and the digits. */
  def sequences(lang: Lang): List[Vector[Char]] =
    val upper = alphabet(lang)
    val lower = upper.toLowerCase + (if lang == Lang.De then "ß" else "")
    List(upper.toVector, lower.toVector, ('0' to '9').toVector)

  /** The units of the field, in its order. Items are separated by commas.
    * `X-Y` is a range in one sequence (backwards for `Y` before `X`); `X-`
    * runs to the end of the sequence and `-Y` from its start; a range whose
    * ends are not in one sequence is dropped. A single character is one
    * unit; a longer item is a word, cut to [[MaxWord]] characters. With
    * `pairs`, a letter that has the other case becomes the pair `Aa`. */
  def units(items: String, pairs: Boolean, lang: Lang): Vector[String] =
    val seqs = sequences(lang)
    def range(from: Option[Char], to: Option[Char]): Vector[String] =
      seqs.find(s => from.forall(s.contains) && to.forall(s.contains)) match
        case None => Vector.empty
        case Some(s) =>
          val i = from.fold(0)(s.indexOf(_))
          val j = to.fold(s.size - 1)(s.indexOf(_))
          (if i <= j then s.slice(i, j + 1) else s.slice(j, i + 1).reverse).map(_.toString)
    def pair(u: String): String =
      if u.length != 1 then u
      else
        val c = u.head
        val (up, low) = (c.toUpper, c.toLower)
        if up == low || up.toString.toUpperCase.length != 1 then u else s"$up$low"
    items.split(',').toVector.map(_.trim).filter(_.nonEmpty).flatMap { item =>
      item.toList match
        case List(a, '-', b) => range(Some(a), Some(b))
        case List(a, '-')    => range(Some(a), None)
        case List('-', b)    => range(None, Some(b))
        case List(_)         => Vector(item)
        case _               => Vector(item.take(MaxWord))
    }.map(u => if pairs then pair(u) else u)

  // ---------- presets ----------

  val sheetPresets: List[SheetBuilder.Preset[SheetConfig]] = List(
    SheetBuilder.Preset("easy", form(_.presetEasy),
      SheetConfig("A-", pairs = false, words = false, Guide.Trace, Size.Big, cols2 = false, random = false)),
    SheetBuilder.Preset("medium", form(_.presetMedium),
      SheetConfig("a-", pairs = false, words = false, Guide.Fade, Size.Small, cols2 = true, random = false)),
    SheetBuilder.Preset("hard", form(_.presetHard),
      SheetConfig("", pairs = false, words = true, Guide.Write, Size.Small, cols2 = false, random = false))
  )

  // ---------- codec ----------

  /** The field text in the token: letters (of any language), digits, `-`
    * and `,` stay as they are; `.` (the token separator) and other signs
    * are percent-encoded. */
  private def escape(s: String): String =
    val b = new StringBuilder
    var i = 0
    while i < s.length do
      val cp = s.codePointAt(i)
      val part = s.substring(i, i + Character.charCount(cp))
      b ++= (
        if Character.isLetterOrDigit(cp) || part == "-" || part == "," then part
        else if part == "." then "%2E"
        else
          // A lone surrogate cannot be encoded: drop it.
          try js.URIUtils.encodeURIComponent(part).replace("!", "%21").replace("~", "%7E")
          catch case _: js.JavaScriptException => ""
      )
      i += part.length
    b.result()

  private def unescape(s: String): String =
    try js.URIUtils.decodeURIComponent(s)
    catch case _: js.JavaScriptException => s

  /** The recipe as one URL path segment, for example `t~A-.trace.big`, with
    * `.cols2`, `.pairs`, `.words` and `.random` when on. No `t~` token
    * means an empty field. */
  def encodeConfig(c: SheetConfig): String =
    def flag(on: Boolean, t: String) = if on then s".$t" else ""
    val head = if c.items.isEmpty then Nil else List(s"t~${escape(c.items)}")
    val flags = if c.words then List("words") else Nil
    (head ++ flags ++ List(c.guide.toString.toLowerCase, c.size.toString.toLowerCase)).mkString(".") +
      flag(c.cols2, "cols2") + flag(c.pairs, "pairs") + flag(c.random, "random")

  /** The recipe from a URL path segment. The order of tokens does not
    * matter. An empty segment gives the first preset. Otherwise a bad or
    * missing guide or size keeps the value of the first preset, the field
    * is empty when missing, and flags are off when missing. */
  def decodeConfig(token: String): SheetConfig =
    val first = sheetPresets.head.config
    if token.isEmpty then first
    else
      val start = first.copy(items = "", pairs = false, words = false, cols2 = false, random = false)
      token.split('.').foldLeft(start) { (c, t) =>
        t match
          case "cols2"  => c.copy(cols2 = true)
          case "pairs"  => c.copy(pairs = true)
          case "words"  => c.copy(words = true)
          case "random" => c.copy(random = true)
          case _ if t.startsWith("t~") => c.copy(items = unescape(t.drop(2)).take(MaxItems))
          case _ =>
            SheetBuilder.named(Guide.values, t).map(g => c.copy(guide = g))
              .orElse(SheetBuilder.named(Size.values, t).map(s => c.copy(size = s)))
              .getOrElse(c)
      }

  /** The old workbook sources (one per character set), mapped to the token
    * of the same content: fade, small rows, one column. */
  val legacyTokens: Map[String, String] =
    val old = SheetConfig("", pairs = false, words = false, Guide.Fade, Size.Small, cols2 = false, random = false)
    Map(
      "letter-tracing-upper"   -> old.copy(items = "A-"),
      "letter-tracing-lower"   -> old.copy(items = "a-"),
      "letter-tracing-numbers" -> old.copy(items = "0-9"),
      "letter-tracing-random"  -> old.copy(items = "A-,a-,0-9", random = true)
    ).view.mapValues(encodeConfig).toMap

  // ---------- rows ----------

  /** A place for one unit in a row: the dark model, a grey or faint copy
    * to trace, or empty space to write. */
  enum Slot:
    case Model, Grey, Faint, Empty

  /** One ruled row. `unit = None` is an empty row (free writing).
    * `picture` is the picture of a picture word. `scale` (at most 1) makes
    * the lines and letters of the row smaller when two units do not fit. */
  final case class TraceRow(unit: Option[String], picture: Option[String], slots: Vector[Slot], scale: Double)

  /** One page: one or two columns of rows, top to bottom. */
  final case class TracePage(columns: Vector[Vector[TraceRow]])

  /** The slots of a row of `n` slots (at least 2): the model, then the
    * copies of the guide level. Fade: about half of the copies grey, then
    * one faint, then empty space to write (a row of 7 gives 3 grey, 1
    * faint, 2 empty). */
  def slotsFor(guide: Guide, n: Int): Vector[Slot] =
    val k = math.max(1, n - 1)
    val copies = guide match
      case Guide.Trace => Vector.fill(k)(Slot.Grey)
      case Guide.Write => Slot.Grey +: Vector.fill(k - 1)(Slot.Empty)
      case Guide.Fade =>
        val grey = math.max(1, math.round(k * 0.5).toInt)
        val faint = math.min(1, k - grey)
        Vector.fill(grey)(Slot.Grey) ++ Vector.fill(faint)(Slot.Faint) ++ Vector.fill(k - grey - faint)(Slot.Empty)
    Slot.Model +: copies

  /** The geometry of a page in mm, shared by the row model and the body.
    * The font metrics are those of Andika Bold. */
  object Geom:
    /** The height of the rows of a page (the page title is above it). */
    val BodyH = 245.0
    val ColumnGap = 6.0
    val FullW = 186.0
    def rowW(cols2: Boolean): Double = if cols2 then (FullW - ColumnGap) / 2 else FullW
    def rowH(size: Size): Double = BodyH / size.rows
    /** The font size: the cap height is 0.725 em. */
    def em(size: Size): Double = rowH(size) * 0.62
    val CapEm = 0.725
    val XEm = 0.508
    /** The top line (cap height) and the base line, as parts of the row height. */
    val TopY = 0.17
    def baseY: Double = TopY + 0.62 * CapEm
    /** The space between two units and the width of a picture, in em. */
    val GapEm = 0.4
    val PictureEm = 1.3
    /** A single character always takes the same width, so the slots of
      * rows line up. */
    val CharEm = 0.75

    /** The width of a unit in em: conservative advances of Andika Bold. */
    def unitEm(unit: String): Double =
      if unit.length == 1 then CharEm
      else unit.map { c =>
        if "WMmwŁ".contains(c) then 1.05
        else if c.isUpper then 0.8
        else if c.isLower then 0.65
        else if c.isDigit then 0.61
        else 0.5
      }.sum

  /** The slots that fit in a row for `unit` when the row is drawn at
    * `scale`. */
  private def slotsAt(unit: String, c: SheetConfig, picture: Boolean, scale: Double): Int =
    val em = Geom.em(c.size)
    val avail = Geom.rowW(c.cols2) / scale - (if picture then Geom.PictureEm * em else 0.0)
    val pitch = (Geom.unitEm(unit) + Geom.GapEm) * em
    ((avail + Geom.GapEm * em) / pitch + 1e-9).toInt

  /** The slots that fit in a row for `unit`, and the scale: 1 when two or
    * more fit, else the scale that makes two fit. */
  def fit(unit: String, c: SheetConfig, picture: Boolean): (Int, Double) =
    val n = slotsAt(unit, c, picture, 1.0)
    if n >= 2 then (n, 1.0)
    else
      val em = Geom.em(c.size)
      val pitch = (Geom.unitEm(unit) + Geom.GapEm) * em
      val need = (if picture then Geom.PictureEm * em else 0.0) + 2 * pitch - Geom.GapEm * em
      (2, Geom.rowW(c.cols2) / need)

  /** The letters of picture words for a size: at least two words fit in a
    * row. */
  def wordRange(size: Size): (Int, Int) = size match
    case Size.Big    => (3, 4)
    case Size.Medium => (3, 5)
    case Size.Small  => (3, 6)

  // ---------- pages ----------

  /** Units dealt one by one: in order and again from the start, or (random)
    * as a shuffled deck that every unit leaves once before any repeats. */
  private final class Deal[A](all: Vector[A], shuffle: Boolean, rng: scala.util.Random):
    private var left = Vector.empty[A]
    def next(): A =
      if left.isEmpty then left = if shuffle then rng.shuffle(all) else all
      val a = left.head
      left = left.tail
      a

  /** `n` pages. The rows of all pages come from one RNG in order, so page k
    * does not change when pages are added after it. */
  def sheetPages(c: SheetConfig, n: Int, seed: Long, lang: Lang): IndexedSeq[TracePage] =
    val rng = new scala.util.Random(seed)
    val perPage = c.size.rows * (if c.cols2 then 2 else 1)
    val field = units(c.items, c.pairs, lang)
    // Picture words are a mode of their own: the field is not used then.
    val fieldDeal = Option.when(field.nonEmpty && !c.words)(Deal(field, c.random, rng))
    val wordDeal = Option.when(c.words) {
      val (lo, hi) = wordRange(c.size)
      Deal(WordBuilderBank.entriesInRange(lang, lo, hi), shuffle = true, rng)
    }
    // (unit, picture) of a row; None is an empty row.
    def fieldItem(d: Deal[String]) = Some((d.next(), None))
    def wordItem(d: Deal[WordBuilderBank.Entry]) = { val e = d.next(); Some((e.word, Some(e.emoji))) }
    Vector.fill(math.max(n, SheetBuilder.MaxPages)) {
      val items: Vector[Option[(String, Option[String])]] = (fieldDeal, wordDeal) match
        case (_, Some(w))    => Vector.fill(perPage)(wordItem(w))
        case (Some(f), None) => Vector.fill(perPage)(fieldItem(f))
        case (None, None)    => Vector.fill(perPage)(None)
      // All rows of a page share the smallest scale, so the letter size
      // does not change from row to row.
      val scale = (1.0 +: items.flatten.map((u, p) => fit(u, c, p.nonEmpty)._2)).min
      val rows = items.map {
        case Some((u, p)) => TraceRow(Some(u), p, slotsFor(c.guide, math.max(2, slotsAt(u, c, p.nonEmpty, scale))), scale)
        case None         => TraceRow(None, None, Vector.empty, scale)
      }
      TracePage(rows.grouped(c.size.rows).toVector)
    }.take(n)

  // ---------- sheet builder ----------

  lazy val sheetSpec: SheetBuilder.Spec[SheetConfig, TracePage] = SheetBuilder.Spec(
    testIdPrefix = "lt",
    presets = sheetPresets,
    encode = encodeConfig,
    decode = decodeConfig,
    title = _ => _.letterTracing.printTitle,
    pagesOf = sheetPages,
    body = body,
    form = sheetForm,
    newLabel = form(_.newSheet)
  )

  /** The settings token of a preset (the first preset for an unknown id),
    * for workbook rows. */
  def presetToken(presetId: String): String = SheetBuilder.presetToken(sheetSpec, presetId)

  /** The workbook row label: the preset name, otherwise the field text (or
    * "Picture words") and the size, for example "m-p, Ola · Medium". */
  def tokenSummary(token: String): Strings => String =
    val c = decodeConfig(token)
    SheetBuilder.presetName(sheetSpec, c).getOrElse { str =>
      val f = str.letterTracing.form
      val what = if c.words then f.pictureWords else if c.items.trim.isEmpty then "—" else c.items.trim
      s"$what · ${sizeName(c.size)(f)}"
    }

  /** A label of the sheet form. */
  private def form(f: Strings.TraceForm => String): Strings => String = str => f(str.letterTracing.form)

  private def sizeName(size: Size)(f: Strings.TraceForm): String = size match
    case Size.Big    => f.big
    case Size.Medium => f.medium
    case Size.Small  => f.small

  private def guideName(guide: Guide)(f: Strings.TraceForm): String = guide match
    case Guide.Trace => f.trace
    case Guide.Fade  => f.fade
    case Guide.Write => f.write

  // ---------- body ----------

  private def num(d: Double): String = f"$d%.2f"

  /** One ruled row as SVG, in mm: the top line, the dashed line at the
    * x-height and the base line, then the picture and the slots. */
  private def rowSvg(r: TraceRow, c: SheetConfig): SvgElement =
    val (w, h, em) = (Geom.rowW(c.cols2), Geom.rowH(c.size), Geom.em(c.size))
    val sc = r.scale
    // The content is drawn at full size in a width of w / sc, then scaled
    // around the middle of the row.
    val inner = w / sc
    val (top, base) = (Geom.TopY * h, Geom.baseY * h)
    val mid = base - Geom.XEm * em
    def rule(y: Double, extra: String) =
      svg.line(svg.cls := s"lts-rule $extra".trim, svg.x1 := "0", svg.x2 := num(inner), svg.y1 := num(y), svg.y2 := num(y))
    val picW = if r.picture.nonEmpty then Geom.PictureEm * em else 0.0
    val glyphs = r.unit.toList.flatMap { u =>
      val single = u.length == 1
      val pitch = (Geom.unitEm(u) + Geom.GapEm) * em
      r.slots.zipWithIndex.collect { case (slot, i) if slot != Slot.Empty =>
        val x = picW + i * pitch + (if single then Geom.CharEm * em / 2 else 0.0)
        svg.text(
          svg.cls := s"lts-glyph lts-glyph--${slot.toString.toLowerCase}",
          svg.x := num(x), svg.y := num(base), svg.fontSize := num(em),
          svg.textAnchor := (if single then "middle" else "start"),
          u
        )
      }
    }
    val picture = r.picture.toList.map(p =>
      svg.text(svg.cls := "lts-pic", svg.x := num(picW / 2 - 0.1 * em), svg.y := num(base), svg.fontSize := num(em * 0.9),
        svg.textAnchor := "middle", p))
    svg.svg(
      svg.cls := "lts-row",
      svg.viewBox := s"0 0 ${num(w)} ${num(h)}",
      svg.style := s"height: ${num(h)}mm;",
      svg.g(
        svg.transform := s"translate(0 ${num(h * (1 - sc) / 2)}) scale(${num(sc)})",
        rule(top, ""), rule(mid, "lts-rule--mid"), rule(base, ""),
        picture, glyphs
      )
    )

  /** One page: one or two columns of rows. */
  def body(c: SheetConfig, page: TracePage): HtmlElement =
    div(
      cls := "lts-page",
      cls("lts-page--cols2") := c.cols2,
      page.columns.map(col => div(cls := "lts-col", col.map(rowSvg(_, c))))
    )

  // ---------- form ----------

  /** A button that adds a whole set (`A-`, `a-` or `0-9`) to the field. Its
    * label shows the first and the last character of the set. */
  private def fillButton(config: Var[SheetConfig], name: String, set: Int, token: String): HtmlElement =
    button(
      typ := "button",
      cls := "btn btn--ghost lts-fill",
      dataAttr("testid") := s"lt-fill-$name",
      child.text <-- AppState.lang.signal.map { l =>
        val seq = sequences(l)(set)
        s"${seq.head}–${seq.last}"
      },
      onClick --> { _ =>
        config.update { k =>
          val old = k.items.trim
          k.copy(items = (if old.isEmpty then token else s"$old, $token").take(MaxItems))
        }
      }
    )

  /** The form rows: what to trace (own text or picture words), the text,
    * pairs, guide, size, columns, order. Picture words do not use the text,
    * pairs or order, so these rows are hidden in that mode; their values are
    * kept for when the mode is own text again. */
  private def sheetForm(config: Var[SheetConfig]): HtmlElement =
    val c = config.signal
    def textOnly = display <-- c.map(k => if k.words then "none" else "")
    SheetBuilder.form(
      SheetBuilder.formRow(form(_.what), SheetBuilder.pills(
        "lt-mode", c.map(_.words),
        List((false, "text", s(form(_.ownText))), (true, "words", s(form(_.pictureWords)))),
        w => config.update(_.copy(words = w)))),
      SheetBuilder.formRow(form(_.text), div(
        cls := "lts-what",
        input(
          typ := "text",
          cls := "lts-items",
          dataAttr("testid") := "lt-items",
          maxLength := MaxItems,
          placeholder <-- s(form(_.placeholder)),
          controlled(
            value <-- c.map(_.items),
            onInput.mapToValue --> (v => config.update(_.copy(items = v)))
          )
        ),
        div(cls := "row lts-fills",
          fillButton(config, "upper", 0, "A-"),
          fillButton(config, "lower", 1, "a-"),
          fillButton(config, "digits", 2, "0-9"))
      )).amend(textOnly),
      SheetBuilder.flag(config, "lt-pairs", form(_.pairs), _.pairs, k => k.copy(pairs = !k.pairs)).amend(textOnly),
      SheetBuilder.formRow(form(_.guide), SheetBuilder.pills(
        "lt-guide", c.map(_.guide),
        Guide.values.toList.map(g => (g, g.toString.toLowerCase, s(form(guideName(g))))),
        g => config.update(_.copy(guide = g)))),
      SheetBuilder.formRow(form(_.size), SheetBuilder.pills(
        "lt-size", c.map(_.size),
        Size.values.toList.map(z => (z, z.toString.toLowerCase, s(form(sizeName(z))))),
        z => config.update(_.copy(size = z)))),
      SheetBuilder.flag(config, "lt-cols2", form(_.cols2), _.cols2, k => k.copy(cols2 = !k.cols2)),
      SheetBuilder.flag(config, "lt-random", form(_.random), _.random, k => k.copy(random = !k.random)).amend(textOnly)
    )

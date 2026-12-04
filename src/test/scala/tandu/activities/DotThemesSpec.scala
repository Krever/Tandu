package tandu.activities

import org.scalatest.funsuite.AnyFunSuite
import tandu.i18n.{Lang, Strings}

class DotThemesSpec extends AnyFunSuite:
  import DotThemes.*

  test("at least five themes with eight or more candidate pictures, distinct ids") {
    val _ = assert(themes.size >= 5)
    val _ = assert(themes.map(_.id).distinct.size == themes.size)
    assert(themes.forall(_.pictures.size >= 8), themes.map(t => t.id -> t.pictures.size))
  }

  test("every theme picture is in the pool, and the pool has no repeats") {
    val pool = DotToDot.pool.toSet
    val _ = assert(themes.forall(_.pictures.forall(pool)), themes.flatMap(_.pictures).filterNot(pool))
    val _ = assert(DotToDot.pool.distinct.size == DotToDot.pool.size)
    assert(themes.forall(t => t.pictures.distinct.size == t.pictures.size))
  }

  test("theme names in all languages") {
    for lang <- Lang.values; t <- themes do
      val _ = assert(t.name(Strings.of(lang).dotToDot.form.themes).trim.nonEmpty, (lang, t.id))
  }

  test("no picture of two objects in the pool (only one object would get dots)") {
    val pairs = Set("🧦", "🧤", "🎿", "🎲")
    assert(DotToDot.pool.filter(pairs).isEmpty, DotToDot.pool.filter(pairs))
  }

  test("an anchor picture is in its theme; the dinosaur scenes have a dinosaur") {
    val _ = assert(themes.forall(t => t.anchor.forall(t.pictures.contains)))
    assert(themes.find(_.id == "dinosaurs").flatMap(_.anchor).contains("🦕"))
  }

  test("pictures that look alike are not in one scene") {
    for (a, b) <- Seq("🏠" -> "🏡", "⭐" -> "🌟", "🌙" -> "🌛", "🌕" -> "🌍", "🐑" -> "🐏", "🐅" -> "🐆", "🦍" -> "🦧") do
      val _ = assert(alike(a, b) && alike(b, a), (a, b))
    val _ = assert(!alike("🐟", "🐳"))
    assert(!alike("🐟", "🐟"))
  }

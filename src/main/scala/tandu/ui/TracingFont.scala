package tandu.ui

import org.scalajs.dom

import scala.scalajs.js

/** The font of the Letter Tracing letters: Andika Bold, cut down (see
  * `scripts/tracing-font.mjs`). The download starts at the start of the
  * app, so the preview and the print show the correct letter shapes. */
object TracingFont:

  val Family = "Tandu Tracing"

  /** The CSS font of a glyph of `px` pixels, with a fallback. */
  def css(px: Int): String = s"""700 ${px}px "$Family", system-ui, sans-serif"""

  private var loading: Option[js.Promise[Any]] = None

  /** Settles when the font is loaded, or when the browser cannot load it. */
  def ready: js.Promise[Any] = loading.getOrElse(start())

  /** Start the font download. Call it one time at the start of the app. */
  def preload(): Unit = { val _ = ready }

  private def start(): js.Promise[Any] =
    val fonts = dom.document.asInstanceOf[js.Dynamic].fonts
    val p: js.Promise[Any] =
      if js.isUndefined(fonts) then js.Promise.resolve[Any](())
      else fonts.load(css(16), "Aa").asInstanceOf[js.Promise[Any]]
    loading = Some(p)
    p

package tandu.activities

import tandu.i18n.Strings

/** The themes of Dot-to-Dot scenes: a name and the pictures that a scene
  * of the theme can show. A picture that does not trace well at a scene
  * size is skipped (see the /lab/levels page). */
object DotThemes:

  /** A theme. When the theme has an `anchor`, each scene of it tries that
    * picture first, so that the scene shows what the name says. */
  final case class Theme(id: String, name: Strings.DotThemes => String, pictures: Vector[String], anchor: Option[String] = None)

  val themes: Vector[Theme] = Vector(
    Theme("sea", _.sea, Vector("🐟", "🐠", "🐡", "🐳", "🐋", "🐬", "🦈", "🐚", "🦭", "🐢")),
    Theme("farm", _.farm, Vector("🐄", "🐖", "🐔", "🐑", "🚜", "🦆", "🐇", "🐕", "🐈", "🦃", "🐏", "🐤", "🐃")),
    Theme("forest", _.forest, Vector("🦔", "🦊", "🦉", "🍄", "🌲", "🐿️", "🐌", "🐻", "🦡", "🌳", "🍂", "🦝", "🐺", "🦫", "🐗")),
    Theme("jungle", _.jungle, Vector("🐘", "🦁", "🐒", "🐍", "🦜", "🐊", "🦍", "🐅", "🦛", "🦏", "🦓", "🦧", "🐆", "🦥")),
    Theme("space", _.space, Vector("🚀", "🌙", "🪐", "🛸", "⭐", "🛰️", "☄️", "🌍", "👽", "🌟", "🌕", "🌛")),
    Theme("garden", _.garden, Vector("🌷", "🦋", "🐌", "🌸", "🌹", "🐛", "🌼", "🌺", "🍓", "🥕")),
    Theme("town", _.town, Vector("🚗", "🚌", "🏠", "🌳", "🚒", "🚓", "🚑", "🚕", "🏪", "🏢", "🚚", "🚙", "🏡", "🚐")),
    Theme("sky", _.sky, Vector("☀️", "☁️", "🐦", "✈️", "🎈", "🪁", "🦅", "⚡", "🦇", "🪂", "🦢", "🌙", "🌈")),
    Theme("winter", _.winter, Vector("⛄", "🐧", "🎄", "🌲", "🐻‍❄️", "⛸️", "☃️", "🏔️", "🦭")),
    // 🦕 is the only dinosaur that traces well, so it leads each scene.
    Theme("dinosaurs", _.dinosaurs, Vector("🦕", "🌋", "🥚", "🦴", "🐊", "🐢", "🦣", "🪨", "☄️", "🐚", "🦤", "🪺"), anchor = Some("🦕"))
  )

  /** Groups of pictures that look alike: a scene shows at most one picture
    * of a group. */
  private val alikeGroups: Vector[Set[String]] = Vector(
    Set("🏠", "🏡"), Set("⭐", "🌟"), Set("🌙", "🌛"), Set("🌕", "🌍"), Set("🐑", "🐏"),
    Set("🐅", "🐆"), Set("🦍", "🦧"), Set("🚓", "🚕", "🚙"), Set("🐟", "🐠")
  )

  /** True when the two different pictures `a` and `b` look alike. */
  def alike(a: String, b: String): Boolean = a != b && alikeGroups.exists(g => g(a) && g(b))

  /** More single pictures for the normal levels (not in a theme). */
  val extraPictures: Vector[String] = Vector(
    "🍇", "🍑", "🥝", "🥥", "🍪", "🎂", "🧃", "🥛", "🍼", "⏰️", "⌚️", "📷", "✏️",
    "🖍️", "📌", "🧩", "🪀", "🎨", "🥁", "🛼", "🛹", "🚃", "🛥️", "🛻",
    "🏀", "🏈", "🏐", "🥏", "🧭", "🧽", "🪆", "🎠",
    "🕯️", "👑", "💎", "👓", "👜", "🎒", "👞", "🩴", "🍅", "🥦", "🌶️", "🥔",
    "🧅", "🍞", "🧇", "🥞", "🍿", "🧂", "🫖", "🍵", "🥄", "🔪", "🚿", "🪥", "🧴", "📚", "📦", "🥇", "🎯", "🔍", "🎤", "📻", "💻", "🖨️", "🕰️", "🛎️", "🌂", "🔧", "🔩", "🛢️",
    "🏺"
  )

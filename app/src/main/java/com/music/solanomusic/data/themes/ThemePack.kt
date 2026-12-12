package com.music.solanomusic.data.themes

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The `manifest.json` of a theme zip. Data only: a theme never carries code. */
@Serializable
data class ThemeManifest(
    val format: Int = 1,
    val id: String,
    val name: String,
    val author: String = "",
    val dark: Boolean = true,
    val colors: ThemeColorSet,
    /** Corner radius in dp for components that follow MaterialTheme.shapes. */
    val corners: Int? = null,
    val font: ThemeFont? = null,
    /** An image behind the whole app. */
    val background: ThemeBackgroundSpec? = null,
    /** Images that float over or under the pages. */
    val floating: List<ThemeFloatingImage> = emptyList(),
    val mini: ThemeMiniSpec? = null,
    val bar: ThemeBarSpec? = null,
    /** Colours for the settings pages. */
    val settings: ThemeSettingsSpec? = null,
    /** The full player: backdrop, buttons and progress bar. */
    val player: ThemePlayerSpec? = null,
) {
    /** Every file the manifest points at. */
    fun files(): List<String> =
        listOfNotNull(
            font?.regular, font?.bold, background?.image, mini?.image, player?.background?.image, player?.cover?.frame?.image,
            player?.plates?.title?.image, player?.plates?.artist?.image,
            player?.progress?.activeImage, player?.progress?.inactiveImage,
            player?.lyrics?.image, player?.lyrics?.stripImage, player?.controls?.image,
        ) +
            floating.map { it.image } + (player?.stickers?.map { it.image } ?: emptyList()) + (player?.buttons?.images() ?: emptyList())
}

/** Every field is optional; what is left out follows the theme's main colours. */
@Serializable
data class ThemeSettingsSpec(
    /** The page behind the groups. */
    val background: String? = null,
    /** The card each group of rows sits on. */
    val group: String? = null,
    /** Page title and row titles. */
    val title: String? = null,
    /** Row descriptions and values. */
    val subtitle: String? = null,
    /** The small capitals above each group. */
    val header: String? = null,
    val icon: String? = null,
    val divider: String? = null,
    /** Switches, links and the action line under a row. */
    val accent: String? = null,
    val corners: Int? = null,
)

@Serializable
data class ThemePlayerSpec(
    val background: ThemePlayerBackground? = null,
    val buttons: ThemePlayerButtons? = null,
    val progress: ThemeProgressSpec? = null,
    val cover: ThemeCoverSpec? = null,
    /** Pictures over the player's backdrop, behind its controls. A gif or animated webp moves. */
    val stickers: List<ThemeFloatingImage> = emptyList(),
    val lyrics: ThemeLyricsSpec? = null,
    /** Paper strips behind the song title and the artist line. */
    val plates: ThemePlatesSpec? = null,
    /** The bar the previous / play / next buttons sit on. */
    val controls: ThemeControlsSpec? = null,
)

/** Both plates are optional; a line left out keeps the player's plain text. */
@Serializable
data class ThemePlatesSpec(
    val title: ThemePlate? = null,
    val artist: ThemePlate? = null,
)

/**
 * A picture stretched behind one line of text, such as a torn paper strip. The picture covers the
 * line's width and height plus the padding on each side (dp), so it may bleed past the text.
 */
@Serializable
data class ThemePlate(
    val image: String,
    /** Colour of the text on the plate, "#RRGGBB"; none keeps the player's own. */
    val textColor: String? = null,
    /** True centres the text on the plate. */
    val center: Boolean = false,
    val padStart: Int = 12,
    val padEnd: Int = 12,
    val padTop: Int = 2,
    val padBottom: Int = 2,
)

/**
 * The control bar behind the transport row. Give it a picture ([image], drawn stretched, so the
 * border and shadow can be part of it) or draw it from [color], [border] and [shadow]. [height] is
 * the bar's own height in dp; the play button may be taller and stand out of it.
 */
@Serializable
data class ThemeControlsSpec(
    val image: String? = null,
    val color: String? = null,
    val border: String? = null,
    val borderWidth: Int = 2,
    val corners: Int = 20,
    /** A hard offset shadow behind the bar, in this colour. */
    val shadow: String? = null,
    val shadowX: Int = 4,
    val shadowY: Int = 4,
    val height: Int = 64,
    /** Room kept free to the left and right of the bar, in dp. */
    val inset: Int = 0,
)

/** The album art's frame. */
@Serializable
data class ThemeCoverSpec(
    val corners: Int? = null,
    /** "rounded", "circle", "vinyl", "cassette" or "tv". Vinyl, cassette and tv are the player's own cover skins. */
    val shape: String? = null,
    /** Spins the cover while a song plays. Vinyl already spins on its own. */
    val rotate: Boolean = false,
    /** "#RRGGBB" light around the cover; none keeps the usual dark shadow. */
    val glow: String? = null,
    /** How far the glow reaches, in dp (0..40). */
    val glowRadius: Int = 16,
    /** Cover size against the usual one (0.7..1.15). */
    val scale: Float = 1f,
    /** A picture drawn over the cover, such as a polaroid; it follows the cover wherever it sits. */
    val frame: ThemeCoverFrame? = null,
    /** Moves the cover from its usual place, in dp: positive is right and down (-200..200). */
    val offsetX: Int = 0,
    val offsetY: Int = 0,
)

/**
 * A frame for the cover. The picture is scaled and placed so that its window (the part you leave
 * transparent) lands exactly on the cover. The window is given as fractions of the picture, 0 being
 * its left or top edge and 1 its right or bottom edge. The picture is sized so the window is as wide
 * as the cover; a window shorter than it is wide (a polaroid's) is fine, the frame's own border hides
 * the rest of the cover.
 */
@Serializable
data class ThemeCoverFrame(
    val image: String,
    val left: Float = 0.08f,
    val top: Float = 0.06f,
    val right: Float = 0.92f,
    val bottom: Float = 0.78f,
)

/** Where the lyrics sit and what is behind them. */
@Serializable
data class ThemeLyricsSpec(
    /** Colour of the box behind the lyrics; none draws no box. */
    val color: String? = null,
    val opacity: Float = 0.6f,
    val corners: Int = 24,
    /** A picture stretched behind the full lyrics panel; the colour is drawn under it. */
    val image: String? = null,
    /** A picture stretched behind the one-line lyric above the progress bar (a ticket stub, say). */
    val stripImage: String? = null,
    /** Height of that one-line slot in dp when [stripImage] is set (24..140). */
    val stripHeight: Int = 72,
    /** Room for the stub's tab on the left and its notch on the right, in dp. */
    val stripPadStart: Int = 44,
    val stripPadEnd: Int = 16,
    /** Room kept free around the lyrics, in dp. */
    val top: Int = 0,
    val bottom: Int = 0,
    val start: Int = 0,
    val end: Int = 0,
)

/** A colour, and over it an optional picture with a dim. Replaces the artwork backdrop. */
@Serializable
data class ThemePlayerBackground(val color: String, val image: String? = null, val dim: Float = 0.35f)

@Serializable
data class ThemePlayerButtons(
    /** Previous, play, next, and the bottom row. */
    val color: String? = null,
    /** A lit toggle, the like heart, the centre of a CLASSIC play button. */
    val accent: String? = null,
    /** "PRISM", "RING" or "CLASSIC". */
    val style: String? = null,
    /** "circle", "rounded" or "square": the shape of the play disc and the round glyph buttons. */
    val shape: String? = null,
    /** The play button alone: its disc (CLASSIC), ring (RING) or glyph (PRISM). */
    val playColor: String? = null,
    /** True paints the pictures below in [color]; false keeps their own colours. */
    val tint: Boolean = false,
    val previous: String? = null,
    val play: String? = null,
    val pause: String? = null,
    val next: String? = null,
    val shuffle: String? = null,
    val repeat: String? = null,
    val repeatOne: String? = null,
    val like: String? = null,
    val liked: String? = null,
) {
    /** The pictures this theme brings, by the role they play. */
    fun byRole(): Map<String, String> = listOfNotNull(
        previous?.let { "previous" to it }, play?.let { "play" to it }, pause?.let { "pause" to it },
        next?.let { "next" to it }, shuffle?.let { "shuffle" to it }, repeat?.let { "repeat" to it },
        repeatOne?.let { "repeatOne" to it }, like?.let { "like" to it }, liked?.let { "liked" to it },
    ).toMap()

    fun images(): List<String> = byRole().values.toList()
}

@Serializable
data class ThemeProgressSpec(
    val active: String? = null,
    val inactive: String? = null,
    /** "THIN", "PILL", "CLASSIC", "BOLD", "WAVEFORM" or "RIBBONS". */
    val style: String? = null,
    /** Picture tiled along the part already played; it replaces [active]. */
    val activeImage: String? = null,
    /** Picture tiled along the part still to play, such as stripes; it replaces [inactive]. */
    val inactiveImage: String? = null,
    /** Height of the bar in dp (4..40); none follows the style. */
    val height: Int? = null,
)

@Serializable
data class ThemeBackgroundSpec(val image: String, val dim: Float = 0.35f)

@Serializable
data class ThemeFloatingImage(
    val image: String,
    /** Centre of the image, as a fraction of the screen: 0 is left or top, 1 is right or bottom. */
    val x: Float,
    val y: Float,
    /** Width in dp; the height follows the picture. */
    val width: Int = 96,
    val opacity: Float = 1f,
    val rotation: Float = 0f,
    /** "float", "drift", "pulse", "spin", "sway" or "none". */
    val animate: String = "float",
    /** dp for float and drift, percent for pulse, degrees each way for sway. */
    val amount: Float = 8f,
    /** One leg of the movement, in milliseconds. */
    val duration: Int = 2800,
    /** True draws it over the page instead of behind it. It never takes touches. */
    val front: Boolean = false,
    /**
     * Pins the picture to a corner or edge so it keeps its place on any screen: "top-start",
     * "top-end", "bottom-start", "bottom-end", "top", "bottom", "start", "end" or "center". With an
     * anchor, [x] and [y] are margins in dp from that edge (right and down are positive), not fractions.
     */
    val anchor: String? = null,
)

@Serializable
data class ThemeMiniSpec(
    val color: String,
    val border: String? = null,
    val corners: Int = 20,
    /** Decoration drawn inside the bar, behind the buttons. */
    val image: String? = null,
    /** A small bounce on play and pause. */
    val bounce: Boolean = true,
)

@Serializable
data class ThemeBarSpec(
    val color: String,
    val active: String,
    val inactive: String,
    val border: String? = null,
    val corners: Int = 24,
)

/** Colours as "#RRGGBB". */
@Serializable
data class ThemeColorSet(
    val accent: String,
    val background: String,
    val surface: String,
    val card: String,
    val text: String,
    val textSecondary: String,
    val outline: String,
)

/** Paths relative to the manifest. */
@Serializable
data class ThemeFont(val regular: String, val bold: String? = null)

object ThemeManifestParser {
    private val json = Json { ignoreUnknownKeys = true }
    private val hex = Regex("#[0-9A-Fa-f]{6}")

    /** Opaque ARGB for "#RRGGBB". */
    fun argb(value: String): Int {
        require(hex.matches(value)) { "Color no válido: $value" }
        return 0xFF000000.toInt() or value.substring(1).toInt(16)
    }

    fun parse(text: String): ThemeManifest {
        val manifest = json.decodeFromString(ThemeManifest.serializer(), text)
        require(manifest.format == 1) { "Formato de tema no compatible: ${manifest.format}" }
        require(manifest.name.isNotBlank()) { "El tema no tiene nombre" }
        val c = manifest.colors
        listOf(c.accent, c.background, c.surface, c.card, c.text, c.textSecondary, c.outline)
            .forEach { argb(it) }
        // A theme must never leave the app unreadable, or there is no way back out of it.
        require(contrast(argb(c.text), argb(c.background)) >= 3.0) { "El texto no se lee sobre el fondo" }
        require(contrast(argb(c.text), argb(c.surface)) >= 3.0) { "El texto no se lee sobre la superficie" }
        require(contrast(argb(c.text), argb(c.card)) >= 3.0) { "El texto no se lee sobre las tarjetas" }
        require(manifest.floating.size <= 8) { "Máximo 8 imágenes flotantes" }
        (manifest.floating + (manifest.player?.stickers ?: emptyList())).forEach { f ->
            require(f.anchor == null || f.anchor in anchors) { "Ancla no válida: ${f.anchor}" }
        }
        manifest.mini?.let { mini ->
            mini.border?.let { argb(it) }
            require(contrast(argb(c.text), argb(mini.color)) >= 3.0) { "El texto no se lee en el mini reproductor" }
        }
        manifest.bar?.let { bar ->
            bar.border?.let { argb(it) }
            require(contrast(argb(bar.active), argb(bar.color)) >= 2.0) { "La pestaña activa no se ve en la barra" }
            require(contrast(argb(bar.inactive), argb(bar.color)) >= 2.0) { "Las pestañas no se ven en la barra" }
        }
        manifest.settings?.let { s ->
            listOfNotNull(s.background, s.group, s.title, s.subtitle, s.header, s.icon, s.divider, s.accent).forEach { argb(it) }
            // The settings pages are where the way back lives, so their text must stay readable.
            val page = s.background ?: c.background
            require(contrast(argb(s.title ?: c.text), argb(page)) >= 3.0) { "El título de ajustes no se lee sobre el fondo" }
            require(contrast(argb(s.title ?: c.text), argb(s.group ?: c.card)) >= 3.0) { "El texto de ajustes no se lee sobre las tarjetas" }
        }
        manifest.player?.let { p ->
            require(p.stickers.size <= 8) { "Máximo 8 stickers en el player" }
            p.lyrics?.color?.let { argb(it) }
            p.cover?.shape?.let { require(it in coverShapes) { "Forma de carátula no válida: $it" } }
            p.cover?.glow?.let { argb(it) }
            p.cover?.frame?.let { f ->
                require(f.left in 0f..1f && f.right in 0f..1f && f.top in 0f..1f && f.bottom in 0f..1f) { "La ventana del marco debe estar entre 0 y 1" }
                require(f.right - f.left >= 0.2f && f.bottom - f.top >= 0.2f) { "La ventana del marco es demasiado pequeña" }
            }
            p.plates?.let { pl ->
                listOfNotNull(pl.title, pl.artist).forEach { plate -> plate.textColor?.let { argb(it) } }
            }
            p.controls?.let { c2 ->
                listOfNotNull(c2.color, c2.border, c2.shadow).forEach { argb(it) }
                require(c2.height in 40..120) { "La altura de la barra de controles debe estar entre 40 y 120" }
            }
            p.progress?.height?.let { require(it in 4..40) { "La altura de la barra de progreso debe estar entre 4 y 40" } }
            p.background?.let { argb(it.color) }
            p.buttons?.let { b ->
                listOfNotNull(b.color, b.accent, b.playColor).forEach { argb(it) }
                require(b.style == null || b.style in playButtonStyles) { "Estilo de botón no válido: ${b.style}" }
                require(b.shape == null || b.shape in buttonShapes) { "Forma de botón no válida: ${b.shape}" }
            }
            p.progress?.let { g ->
                listOfNotNull(g.active, g.inactive).forEach { argb(it) }
                require(g.style == null || g.style in progressStyles) { "Estilo de barra no válido: ${g.style}" }
            }
        }
        return manifest
    }

    private val anchors = setOf(
        "top-start", "top-end", "bottom-start", "bottom-end", "top", "bottom", "start", "end", "center",
    )
    private val playButtonStyles = setOf("PRISM", "RING", "CLASSIC")
    private val buttonShapes = setOf("circle", "rounded", "square")
    private val coverShapes = setOf("rounded", "circle", "vinyl", "cassette", "tv")
    private val progressStyles = setOf("THIN", "PILL", "CLASSIC", "BOLD", "WAVEFORM", "RIBBONS")

    private fun contrast(a: Int, b: Int): Double {
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.04045) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        fun luminance(color: Int) =
            0.2126 * channel(color shr 16 and 0xFF) +
                0.7152 * channel(color shr 8 and 0xFF) +
                0.0722 * channel(color and 0xFF)
        val x = luminance(a)
        val y = luminance(b)
        return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
    }
}

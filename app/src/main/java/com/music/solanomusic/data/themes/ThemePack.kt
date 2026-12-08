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
) {
    /** Every file the manifest points at. */
    fun files(): List<String> =
        listOfNotNull(font?.regular, font?.bold, background?.image, mini?.image) + floating.map { it.image }
}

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
    /** "float", "drift", "pulse", "spin" or "none". */
    val animate: String = "float",
    /** dp for float and drift, percent for pulse. */
    val amount: Float = 8f,
    /** One leg of the movement, in milliseconds. */
    val duration: Int = 2800,
    /** True draws it over the page instead of behind it. It never takes touches. */
    val front: Boolean = false,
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
        manifest.mini?.let { mini ->
            mini.border?.let { argb(it) }
            require(contrast(argb(c.text), argb(mini.color)) >= 3.0) { "El texto no se lee en el mini reproductor" }
        }
        manifest.bar?.let { bar ->
            bar.border?.let { argb(it) }
            require(contrast(argb(bar.active), argb(bar.color)) >= 2.0) { "La pestaña activa no se ve en la barra" }
            require(contrast(argb(bar.inactive), argb(bar.color)) >= 2.0) { "Las pestañas no se ven en la barra" }
        }
        return manifest
    }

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

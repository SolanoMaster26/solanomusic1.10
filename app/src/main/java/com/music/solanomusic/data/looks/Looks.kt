package com.music.solanomusic.data.looks

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import java.util.zip.Inflater

/**
 * Icon style carried by a Look (Appearance → Icons).
 * Compatible with Prism's LookIcons so shared looks keep their icon settings.
 */
@Serializable
data class LookIcons(
    val pack: String = "PRISM",
    val weight: String = "REGULAR",
    val rounded: Boolean = true,
    val likeStar: Boolean = false,
    /** OUTLINE, DUOTONE or FILLED */
    val fill: String = "OUTLINE",
)

/**
 * A Look: named snapshot of appearance settings (theme, colours, player, text, icons…).
 * Format and encoding are compatible with Prism's PRISMLOOK1: codes.
 */
@Serializable
data class Look(
    val id: String,
    val name: String,
    val values: Map<String, String> = emptyMap(),
    val icons: LookIcons = LookIcons(),
    val font: String? = null,
    val created: Long = 0,
    val builtIn: Boolean = false,
    val note: String = "",
    val format: Int = 1,
    /** Filename offered by the Prism community index; never part of a shared code. */
    val galleryFile: String? = null,
) {
    companion object {
        const val BACKDROPS = "backdrops"
        const val FONT_CHOICE = "font_choice"
        const val MAX_NAME = 40
    }
}

/** Per-screen backgrounds stored as one JSON map. */
object Backgrounds {
    private val json = Json { ignoreUnknownKeys = true }
    const val ASSET = "asset:"
    private val solid = Regex("COLOR\\|#([0-9A-Fa-f]{6})")

    fun colorOf(v: String?): Int? =
        v?.let(solid::matchEntire)?.let { 0xFF000000.toInt() or it.groupValues[1].toInt(16) }

    fun colorValue(argb: Int): String =
        "COLOR|#" + (argb and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

    fun parse(tagged: String?): Map<String, String> =
        LookValue.text(tagged)?.let {
            runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull()
        } ?: emptyMap()

    fun tag(map: Map<String, String>): String =
        "s:" + json.encodeToString(map)

    fun assetOf(v: String): String? =
        v.takeIf { it.startsWith("PHOTO|$ASSET") }
            ?.substringAfter(ASSET)
            ?.takeIf { it.length == 40 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
}

/**
 * Encode / decode Prism-compatible look codes (`PRISMLOOK1:` + deflated Base64).
 */
object LookCode {
    const val PREFIX = "PRISMLOOK1:"
    const val MAX_QR_CHARS = 1_800
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

    @Serializable
    private data class Wire(
        val n: String,
        val v: Map<String, String> = emptyMap(),
        val i: LookIcons = LookIcons(),
        val f: String? = null,
    )

    fun encode(look: Look): String {
        val raw = json.encodeToString(
            Wire.serializer(),
            Wire(look.name, look.values, look.icons, look.font),
        ).toByteArray(Charsets.UTF_8)
        val deflater = Deflater(Deflater.BEST_COMPRESSION, true)
        deflater.setInput(raw)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!deflater.finished()) out.write(buf, 0, deflater.deflate(buf))
        deflater.end()
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray())
    }

    fun findIn(text: String?): String? {
        val t = text ?: return null
        val at = t.indexOf(PREFIX)
        if (at < 0) return null
        val body = t.substring(at + PREFIX.length)
            .takeWhile { it.isLetterOrDigit() || it == '-' || it == '_' }
        return if (body.isEmpty()) null else PREFIX + body
    }

    /**
     * Decode a PRISMLOOK1: code. [kinds] is the map of allowed keys → kind char
     * (from [LookKinds]). Unknown or wrong-kind values are dropped.
     */
    fun decode(text: String?, kinds: Map<String, Char> = LookKinds.map): Look? = runCatching {
        val code = findIn(text) ?: return null
        val bytes = Base64.getUrlDecoder().decode(code.removePrefix(PREFIX))
        val inflater = Inflater(true)
        inflater.setInput(bytes)
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (!inflater.finished()) {
            val n = inflater.inflate(buf)
            if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) break
            out.write(buf, 0, n)
            if (out.size() > 64 * 1024) return null
        }
        inflater.end()
        val w = json.decodeFromString(Wire.serializer(), out.toString(Charsets.UTF_8.name()))
        sanitized(
            Look(id = "", name = w.n, values = w.v, icons = w.i, font = w.f),
            kinds,
        )
    }.getOrNull()

    fun sanitized(look: Look, kinds: Map<String, Char>): Look {
        val values = look.values
            .filter { (k, v) -> kinds[k]?.let { LookValue.untag(v, it) } != null }
            .toMutableMap()
        values[Look.BACKDROPS]?.let { b ->
            val kept = Backgrounds.parse(b).filter { (screen, v) ->
                screen.length <= 16 &&
                    ('|' !in v && v.length <= 32 ||
                        Backgrounds.assetOf(v) != null ||
                        Backgrounds.colorOf(v) != null)
            }
            if (kept.isEmpty()) values.remove(Look.BACKDROPS)
            else values[Look.BACKDROPS] = Backgrounds.tag(kept)
        }
        val icons = look.icons.let { i ->
            LookIcons(
                pack = i.pack.takeIf { it in setOf("PRISM", "CLASSIC", "SF") } ?: "PRISM",
                weight = i.weight.takeIf { it in setOf("THIN", "REGULAR", "BOLD") } ?: "REGULAR",
                rounded = i.rounded,
                likeStar = i.likeStar,
                fill = i.fill.takeIf { it in setOf("OUTLINE", "DUOTONE", "FILLED") } ?: "OUTLINE",
            )
        }
        val name = look.name.filter { !it.isISOControl() }.trim().take(Look.MAX_NAME)
            .ifBlank { "Look" }
        return look.copy(name = name, values = values, icons = icons)
    }
}

/**
 * Keys a Look is allowed to carry and their value kinds.
 * Subset focused on theme, colours, player, text and icons (Patch 1).
 * Expand later toward full Prism lookSpec.
 */
object LookKinds {
    val map: Map<String, Char> = mapOf(
        // Theme & colours
        "theme_mode" to 's',
        "pure_black" to 'b',
        "color_source" to 's',
        "accent" to 'i',
        "light_style" to 's',
        "accent_exact" to 'b',
        "spectrum_preset" to 's',
        "surface_tint" to 's',
        "surface_tint_strength" to 'f',
        "surface_color" to 'i',
        "contrast" to 's',
        "artwork_swatch" to 's',
        "artwork_vivid" to 'b',
        // Text / type
        "font_choice" to 's',
        "app_font_name" to 's',
        "lyrics_font" to 's',
        "text_scale" to 'f',
        "type_weight" to 's',
        "type_spacing" to 's',
        "title_font" to 's',
        "type_classic" to 'b',
        // Corners / density
        "corners" to 's',
        "ui_density" to 's',
        "corner_scale" to 'f',
        // Player
        "player_layout" to 's',
        "player_background" to 's',
        "player_theme" to 's',          // BitChord-native
        "transport_style" to 's',
        "scrubber_style" to 's',
        "scrubber_color" to 's',
        "artwork_skin" to 's',          // BitChord-native
        "button_color" to 'i',           // BitChord-native
        "player_title_align" to 's',
        "player_times" to 's',
        "canvas_fills_background" to 'b',
        "animated_canvas" to 'b',       // BitChord-native
        "vinyl_tonearm" to 'b',
        "play_ring" to 'b',
        // Mini player
        "mini_player_style" to 's',
        "mini_progress" to 's',
        // Icons (also stored in Look.icons, but some looks put related flags here)
        "controls_classic" to 'b',
        // Motion
        "reduce_motion" to 'b',
        "backdrop_motion" to 'b',
        // Backdrops
        "backdrops" to 's',
        "backdrop_dim" to 'f',
    )
}

/**
 * A few built-in looks inspired by Prism so the feature works out of the box.
 * Names match Prism where possible so shared codes feel familiar.
 */
object BuiltInLooks {
    private fun color(argb: Long) = "i:${argb.toInt()}"

    val all: List<Look> = listOf(
        Look(
            id = "bitchord",
            name = "SolanoMusic",
            builtIn = true,
            note = "Default SolanoMusic look",
        ),
        Look(
            id = "prism",
            name = "Prism",
            builtIn = true,
            note = "Prism default – dark, accent from artwork",
            values = mapOf(
                "theme_mode" to "s:DARK",
                "color_source" to "s:ARTWORK",
                "pure_black" to "b:0",
            ),
            icons = LookIcons(pack = "PRISM", weight = "REGULAR", rounded = true, fill = "OUTLINE"),
        ),
        Look(
            id = "minimal",
            name = "Minimal",
            builtIn = true,
            note = "Black and white, nothing extra",
            values = mapOf(
                "theme_mode" to "s:DARK",
                "pure_black" to "b:1",
                "color_source" to "s:CUSTOM",
                "accent" to color(0xFFFFFFFF),
                "player_background" to "s:BLACK",
                "play_ring" to "b:0",
            ),
            icons = LookIcons(pack = "PRISM", weight = "REGULAR", rounded = true, fill = "OUTLINE"),
        ),
        Look(
            id = "paper",
            name = "Paper",
            builtIn = true,
            note = "Light, warm, serif feel",
            values = mapOf(
                "theme_mode" to "s:LIGHT",
                "font_choice" to "s:SERIF",
                "color_source" to "s:CUSTOM",
                "accent" to color(0xFF8A5A3B),
                "surface_tint" to "s:CUSTOM",
                "surface_color" to color(0xFFD9B98C),
            ),
            icons = LookIcons(pack = "PRISM", weight = "REGULAR", rounded = true, fill = "OUTLINE"),
        ),
        Look(
            id = "vinyl",
            name = "Vinyl",
            builtIn = true,
            note = "Warm record-player feel",
            values = mapOf(
                "theme_mode" to "s:DARK",
                "font_choice" to "s:SERIF",
                "color_source" to "s:CUSTOM",
                "accent" to color(0xFFE0A15A),
                "player_layout" to "s:VINYL",
                "vinyl_tonearm" to "b:1",
                "player_background" to "s:BLUR",
                "player_title_align" to "s:CENTER",
                "transport_style" to "s:OUTLINE",
            ),
            icons = LookIcons(pack = "CLASSIC", weight = "REGULAR", rounded = false, fill = "OUTLINE"),
        ),
        Look(
            id = "classic",
            name = "Classic",
            builtIn = true,
            note = "Prism 1.6 style – classic icons and controls",
            values = mapOf(
                "font_choice" to "s:SYSTEM",
                "type_classic" to "b:1",
                "controls_classic" to "b:1",
                "corners" to "s:ROUND",
                "transport_style" to "s:BUTTON",
                "scrubber_style" to "s:HAIRLINE",
            ),
            icons = LookIcons(pack = "CLASSIC", weight = "REGULAR", rounded = true, fill = "OUTLINE"),
        ),
        Look(
            id = "soft",
            name = "Soft",
            builtIn = true,
            note = "Rounded, pastel, extra soft corners",
            values = mapOf(
                "font_choice" to "s:ROUNDED",
                "corners" to "s:EXTRA",
                "color_source" to "s:CUSTOM",
                "accent" to color(0xFFB79CFF),
            ),
            icons = LookIcons(pack = "PRISM", weight = "REGULAR", rounded = true, fill = "OUTLINE"),
        ),
    )

    fun of(id: String): Look? = all.firstOrNull { it.id == id }
}

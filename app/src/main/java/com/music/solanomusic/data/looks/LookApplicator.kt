package com.music.solanomusic.data.looks

import com.music.solanomusic.data.settings.AppFont
import com.music.solanomusic.data.settings.AppSettings
import com.music.solanomusic.data.settings.PlayerTheme
import com.music.solanomusic.data.settings.ThemeMode

/**
 * Applies a [Look] (from Prism code or built-in) onto [AppSettings].
 *
 * Only keys that BitChord currently understands are applied in Patch 1.
 * Extra Prism keys are stored in [AppSettings.lookExtra] so future patches
 * can pick them up without losing data from shared looks.
 */
object LookApplicator {

    /**
     * Apply [look] to the running settings.
     * Returns the list of keys that were actually applied.
     */
    fun apply(look: Look, settings: AppSettings): List<String> {
        val applied = mutableListOf<String>()

        // --- Theme mode ---
        look.values["theme_mode"]?.let { tagged ->
            val mode = when (LookValue.text(tagged)?.uppercase()) {
                "LIGHT" -> ThemeMode.LIGHT
                "DARK" -> ThemeMode.DARK
                "SYSTEM" -> ThemeMode.SYSTEM
                else -> null
            }
            if (mode != null) {
                settings.setThemeMode(mode)
                applied += "theme_mode"
            }
        }

        // --- Pure black ---
        look.values["pure_black"]?.let { tagged ->
            (LookValue.untag(tagged, 'b') as? Boolean)?.let { on ->
                settings.setPureBlack(on)
                applied += "pure_black"
            }
        }

        // --- Color source + accent ---
        look.values["color_source"]?.let { tagged ->
            LookValue.text(tagged)?.let { src ->
                settings.setColorSource(src.uppercase())
                applied += "color_source"
            }
        }
        look.values["contrast"]?.let { tagged ->
            LookValue.text(tagged)?.let { settings.setTextContrast(it) }
            applied += "contrast"
        }
        look.values["text_scale"]?.let { tagged ->
            (LookValue.untag(tagged, 'f') as? Float)?.let { settings.setTextScale(it) }
            applied += "text_scale"
        }
        look.values["type_weight"]?.let { tagged ->
            LookValue.text(tagged)?.let { settings.setTextWeight(it) }
            applied += "type_weight"
        }
        look.values["type_spacing"]?.let { tagged ->
            LookValue.text(tagged)?.let { settings.setTextSpacing(it) }
            applied += "type_spacing"
        }
        look.values["accent"]?.let { tagged ->
            (LookValue.untag(tagged, 'i') as? Int)?.let { argb ->
                settings.setAccentColor(argb)
                applied += "accent"
            }
        }

        // --- Font ---
        look.values["font_choice"]?.let { tagged ->
            when (LookValue.text(tagged)?.uppercase()) {
                "SYSTEM", "CLEAN", "ROUNDED", "DEFAULT" -> {
                    settings.setAppFont(AppFont.DEFAULT)
                    applied += "font_choice"
                }
                "LEGACY" -> {
                    settings.setAppFont(AppFont.LEGACY)
                    applied += "font_choice"
                }
                "SERIF" -> {
                    settings.setAppFont(AppFont.SERIF)
                    applied += "font_choice"
                }
                "MONOSPACE", "MONO", "GEIST_MONO" -> {
                    settings.setAppFont(AppFont.MONOSPACE)
                    applied += "font_choice"
                }
                "CUSTOM" -> {
                    val installedHash = settings.customFontPath.value?.let { java.io.File(it).name }
                    settings.setAppFont(if (look.font != null && installedHash == look.font) AppFont.CUSTOM else AppFont.DEFAULT)
                    applied += "font_choice"
                }
                else -> Unit
            }
        }
        if (look.font != null && settings.customFontPath.value?.let { java.io.File(it).name } == look.font) {
            settings.setAppFont(AppFont.CUSTOM)
            applied += "font_file"
        }

        // --- Animated canvas (BitChord + Prism canvas_fills_background) ---
        look.values["animated_canvas"]?.let { tagged ->
            (LookValue.untag(tagged, 'b') as? Boolean)?.let { on ->
                settings.setAnimatedCanvas(on)
                applied += "animated_canvas"
            }
        }
        look.values["canvas_fills_background"]?.let { tagged ->
            (LookValue.untag(tagged, 'b') as? Boolean)?.let { on ->
                // When a look wants the canvas to fill the player, turn animated canvas on
                if (on) settings.setAnimatedCanvas(true)
                applied += "canvas_fills_background"
            }
        }

        // --- Reduce motion ---
        look.values["reduce_motion"]?.let { tagged ->
            (LookValue.untag(tagged, 'b') as? Boolean)?.let { on ->
                settings.setReduceAnimation(on)
                applied += "reduce_motion"
            }
        }

        // --- Player theme (BitChord-native mapping from player_background / player_layout) ---
        val playerBg = LookValue.text(look.values["player_background"])
        val playerLayout = LookValue.text(look.values["player_layout"])
        when {
            playerBg.equals("BLACK", ignoreCase = true) -> {
                settings.setPlayerTheme(PlayerTheme.BLACK)
                applied += "player_theme"
            }
            playerLayout.equals("MINIMAL", ignoreCase = true) -> {
                settings.setPlayerTheme(PlayerTheme.SIMPLE)
                applied += "player_theme"
            }
            playerBg.equals("BLUR", ignoreCase = true) -> {
                settings.setPlayerTheme(PlayerTheme.SIMPLE)
                applied += "player_theme"
            }
            playerLayout.equals("VINYL", ignoreCase = true) -> {
                settings.setPlayerTheme(PlayerTheme.LEGACY)
                applied += "player_theme"
            }
            look.values["player_theme"] != null -> {
                when (LookValue.text(look.values["player_theme"])?.uppercase()) {
                    "DEFAULT", "MESH" -> settings.setPlayerTheme(PlayerTheme.DEFAULT)
                    "LEGACY" -> settings.setPlayerTheme(PlayerTheme.LEGACY)
                    "SIMPLE", "BLUR" -> settings.setPlayerTheme(PlayerTheme.SIMPLE)
                    "BLACK" -> settings.setPlayerTheme(PlayerTheme.BLACK)
                }
                applied += "player_theme"
            }
        }
        look.values["transport_style"]?.let { tagged ->
            LookValue.text(tagged)?.let { style ->
                settings.setTransportStyle(when (style.uppercase()) {
                    "OUTLINE", "RING" -> "RING"
                    "BUTTON", "CLASSIC" -> "CLASSIC"
                    else -> "PRISM" // Prism GLYPHS and BitChord's native glyphs
                })
                applied += "transport_style"
            }
        }
        look.values["scrubber_style"]?.let { tagged ->
            LookValue.text(tagged)?.let { style ->
                settings.setScrubberStyle(when (style.uppercase()) {
                    "HAIRLINE", "THIN" -> "THIN"
                    "PILL" -> "PILL"
                    "THREAD" -> "THREAD"
                    "BOLD" -> "BOLD"
                    "INDICATOR", "DOT", "KNOB" -> "INDICATOR"
                    "WAVEFORM", "WAVE", "WAVES" -> "WAVEFORM"
                    "RIBBON", "RIBBONS" -> "RIBBONS"
                    else -> "CLASSIC"
                })
                applied += "scrubber_style"
            }
        }
        look.values["scrubber_color"]?.let { tagged ->
            LookValue.text(tagged)?.let { raw ->
                val hex = Regex("#?([0-9A-Fa-f]{6})").matchEntire(raw.trim())
                when {
                    raw.contains("RAINBOW", ignoreCase = true) -> settings.setScrubberColorMode("RAINBOW")
                    hex != null -> {
                        settings.setScrubberColor(0xFF000000.toInt() or hex.groupValues[1].toInt(16))
                        settings.setScrubberColorMode("CUSTOM")
                    }
                    else -> settings.setScrubberColorMode("DEFAULT")
                }
                applied += "scrubber_color"
            }
        }
        look.values["artwork_skin"]?.let { tagged ->
            LookValue.text(tagged)?.let { skin ->
                settings.setArtworkSkin(skin)
                applied += "artwork_skin"
            }
        }
        look.values["button_color"]?.let { tagged ->
            (LookValue.untag(tagged, 'i') as? Int)?.let {
                settings.setPlayerButtonColor(it)
                applied += "button_color"
            }
        }

        // --- Icons ---
        settings.setIconPack(look.icons.pack)
        settings.setIconWeight(look.icons.weight)
        settings.setIconRounded(look.icons.rounded)
        settings.setIconFill(look.icons.fill)
        settings.setIconLikeStar(look.icons.likeStar)
        applied += "icons"

        // Store everything else so future patches / UI can use it
        val known = applied.toSet() + setOf(
            "theme_mode", "pure_black", "color_source", "accent", "contrast", "text_scale",
            "type_weight", "type_spacing",
            "font_choice", "animated_canvas", "canvas_fills_background",
            "reduce_motion", "player_background", "player_layout", "player_theme",
            "transport_style", "scrubber_style", "scrubber_color", "artwork_skin", "button_color",
        )
        val extra = look.values.filterKeys { it !in known }
        if (extra.isNotEmpty() || look.note.isNotEmpty()) {
            settings.setLookExtra(extra)
            settings.setActiveLookId(look.id.ifBlank { look.name })
            settings.setActiveLookName(look.name)
        } else {
            settings.setActiveLookId(look.id.ifBlank { look.name })
            settings.setActiveLookName(look.name)
        }

        return applied
    }

    /** Captures the current theme, player, text and icon preferences as a shareable look. */
    fun snapshot(settings: AppSettings): Look {
        val values = linkedMapOf<String, String>()
        values["theme_mode"] = "s:" + settings.themeMode.value.name
        values["pure_black"] = LookValue.tag(settings.pureBlack.value) ?: "b:0"
        values["color_source"] = "s:" + settings.colorSource.value
        values["contrast"] = "s:" + settings.textContrast.value
        values["text_scale"] = LookValue.tag(settings.textScale.value) ?: "f:1.0"
        values["type_weight"] = "s:" + settings.textWeight.value
        values["type_spacing"] = "s:" + settings.textSpacing.value
        values["accent"] = LookValue.tag(settings.accentColor.value) ?: "i:0"
        values["font_choice"] = "s:" + settings.appFont.value.name
        values["player_theme"] = "s:" + settings.playerTheme.value.name
        values["transport_style"] = "s:" + settings.transportStyle.value
        values["scrubber_style"] = "s:" + settings.scrubberStyle.value
        values["scrubber_color"] = when (settings.scrubberColorMode.value) {
            "RAINBOW" -> "s:RAINBOW"
            "CUSTOM" -> "s:#%06X".format(settings.scrubberColor.value and 0xFFFFFF)
            else -> "s:DEFAULT"
        }
        values["artwork_skin"] = "s:" + settings.artworkSkin.value
        values["button_color"] = LookValue.tag(settings.playerButtonColor.value) ?: "i:0"
        values["animated_canvas"] = LookValue.tag(settings.animatedCanvas.value) ?: "b:0"
        values["reduce_motion"] = LookValue.tag(settings.reduceAnimation.value) ?: "b:0"
        values.putAll(settings.lookExtra.value)
        return Look(
            id = settings.activeLookId.value.ifBlank { "shared-look" },
            name = settings.activeLookName.value.ifBlank { "My Look" },
            values = values,
            icons = LookIcons(
                pack = settings.iconPack.value,
                weight = settings.iconWeight.value,
                rounded = settings.iconRounded.value,
                likeStar = settings.iconLikeStar.value,
                fill = settings.iconFill.value,
            ),
            font = settings.customFontPath.value?.let { java.io.File(it).name }
                ?.takeIf { it.matches(Regex("[0-9a-f]{40}")) },
        )
    }
    /** Convenience: decode a PRISMLOOK1: string and apply it. */
    fun applyCode(code: String, settings: AppSettings): Look? {
        val look = LookCode.decode(code) ?: return null
        apply(look, settings)
        return look
    }

    /** Apply a built-in look by id. */
    fun applyBuiltIn(id: String, settings: AppSettings): Look? {
        val look = BuiltInLooks.of(id) ?: return null
        apply(look, settings)
        return look
    }
}

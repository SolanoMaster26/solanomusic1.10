package com.music.solanomusic.data.themes

data class ThemeEditorState(
    val id: String = "custom-" + System.currentTimeMillis().toString(36),
    val name: String = "Mi tema",
    val author: String = "",
    val dark: Boolean = true,
    val accent: String = "#7C5CFF",
    val background: String = "#0B0B10",
    val surface: String = "#14141C",
    val card: String = "#1C1C28",
    val text: String = "#F2F2F7",
    val textSecondary: String = "#A1A1B5",
    val outline: String = "#2A2A3A",
    val corners: Int = 16,
    val buttonStyle: String = "PRISM",
    val buttonShape: String = "circle",
    val buttonColor: String = "#F2F2F7",
    val playColor: String = "#7C5CFF",
    val progressActive: String = "#7C5CFF",
    val progressInactive: String = "#2A2A3A",
    val coverShape: String = "circle",
    val coverRotate: Boolean = true,
    val coverGlow: String = "#7C5CFF",
    val coverGlowRadius: Int = 16,
    val coverScale: Float = 1f,
    val coverCorners: Int = 16,
) {
    fun toManifestJson(): String {
        return """
        {
          "format": 1,
          "id": ${jsonStr(id)},
          "name": ${jsonStr(name)},
          "author": ${jsonStr(author)},
          "dark": $dark,
          "colors": {
            "accent": ${jsonStr(accent)},
            "background": ${jsonStr(background)},
            "surface": ${jsonStr(surface)},
            "card": ${jsonStr(card)},
            "text": ${jsonStr(text)},
            "textSecondary": ${jsonStr(textSecondary)},
            "outline": ${jsonStr(outline)}
          },
          "corners": $corners,
          "player": {
            "buttons": {
              "color": ${jsonStr(buttonColor)},
              "accent": ${jsonStr(playColor)},
              "playColor": ${jsonStr(playColor)},
              "style": ${jsonStr(buttonStyle)},
              "shape": ${jsonStr(buttonShape)}
            },
            "progress": {
              "active": ${jsonStr(progressActive)},
              "inactive": ${jsonStr(progressInactive)},
              "style": "PILL"
            },
            "cover": {
              "shape": ${jsonStr(coverShape)},
              "corners": $coverCorners,
              "rotate": $coverRotate,
              "glow": ${jsonStr(coverGlow)},
              "glowRadius": $coverGlowRadius,
              "scale": $coverScale
            }
          },
          "mini": {
            "color": ${jsonStr(card)},
            "corners": 22,
            "bounce": true
          },
          "bar": {
            "color": ${jsonStr(surface)},
            "active": ${jsonStr(accent)},
            "inactive": ${jsonStr(textSecondary)},
            "corners": 24
          }
        }
        """.trimIndent()
    }

    private fun jsonStr(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}

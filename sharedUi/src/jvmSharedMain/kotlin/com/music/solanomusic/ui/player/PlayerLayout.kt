package com.music.solanomusic.ui.player

/**
 * Full-player layouts (Flow, Turntable, Poster, Timeline, Lyrics stage, Big clock, Click wheel).
 *
 * [implemented] false means the layout is recognised and stored but still draws as DEFAULT.
 */
enum class PlayerLayout(val id: String, val implemented: Boolean) {
    DEFAULT("DEFAULT", true),
    FLOW("FLOW", true),
    TURNTABLE("TURNTABLE", true),
    POSTER("POSTER", true),
    TIMELINE("TIMELINE", true),
    LYRICS_STAGE("LYRICS_STAGE", true),
    CLOCK("CLOCK", true),
    WHEEL("WHEEL", true);

    companion object {
        fun from(raw: String?): PlayerLayout =
            values().firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: DEFAULT
    }
}

/** One place that decides which layout really draws. Every new layout screen goes through it. */
object PlayerLayoutPolicy {
    /**
     * The layout the person chose always wins over the theme. While it is not DEFAULT the app
     * hands the player a theme skin without its cover frame, stickers and cover shape (see
     * rememberLayoutPlayerSkin), so the polaroid never meets a layout. A layout that is not built
     * yet falls back to DEFAULT. [themeFramesCover] is kept so callers do not change.
     */
    @Suppress("UNUSED_PARAMETER")
    fun effective(selected: PlayerLayout, themeFramesCover: Boolean): PlayerLayout =
        if (selected.implemented) selected else PlayerLayout.DEFAULT

    /**
     * Layouts drawn as a full-screen layer over the usual player (see PlayerLayoutOverlay): every
     * one but the usual screen itself and the turntable, which is the usual screen with a vinyl cover.
     */
    fun drawsOverlay(layout: PlayerLayout): Boolean = when (layout) {
        PlayerLayout.DEFAULT, PlayerLayout.TURNTABLE -> false
        else -> true
    }

    /** TURNTABLE reuses the VINYL cover skin; nothing is written to the artwork-skin setting. */
    fun artworkSkinFor(layout: PlayerLayout, skinSetting: String): String =
        if (layout == PlayerLayout.TURNTABLE) ArtworkSkin.VINYL else skinSetting
}
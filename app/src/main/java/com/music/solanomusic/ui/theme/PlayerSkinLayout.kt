package com.music.solanomusic.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.music.solanomusic.data.themes.ThemePack
import com.music.solanomusic.ui.player.PlayerSkin

/**
 * The theme's skin for the player. With [plain] (the chosen layout is not DEFAULT) the pieces that
 * dress the cover and would fight a layout are dropped: the cover frame, the stickers, the cover
 * shape / glow / scale / offset. Colours, buttons, progress bar, plates and background stay.
 */
@Composable
fun rememberLayoutPlayerSkin(pack: ThemePack?, plain: Boolean): PlayerSkin? {
    val full = rememberPlayerSkin(pack)
    return remember(full, plain) {
        if (!plain || full == null) {
            full
        } else {
            PlayerSkin(
                buttonColor = full.buttonColor,
                accent = full.accent,
                style = full.style,
                buttonShape = full.buttonShape,
                tintImages = full.tintImages,
                images = full.images,
                progressActive = full.progressActive,
                progressInactive = full.progressInactive,
                progressStyle = full.progressStyle,
                progressActiveImage = full.progressActiveImage,
                progressInactiveImage = full.progressInactiveImage,
                progressHeight = full.progressHeight,
                titlePlate = full.titlePlate,
                artistPlate = full.artistPlate,
                controls = full.controls,
                background = full.background,
                playColor = full.playColor,
                lyrics = full.lyrics,
            )
        }
    }
}
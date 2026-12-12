package com.music.solanomusic

import com.music.solanomusic.ui.player.PlayerLayout
import com.music.solanomusic.ui.player.PlayerLayoutPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerLayoutPolicyTest {
    @Test fun everyLayoutIsBuilt() {
        PlayerLayout.values().forEach { assertTrue(it.id, it.implemented) }
    }

    @Test fun theChosenLayoutDrawsEvenWithAThemeThatFramesTheCover() {
        PlayerLayout.values().forEach {
            assertEquals(it.id, it, PlayerLayoutPolicy.effective(it, themeFramesCover = true))
        }
    }

    @Test fun theChosenLayoutDrawsWithoutAFrameToo() {
        PlayerLayout.values().forEach {
            assertEquals(it.id, it, PlayerLayoutPolicy.effective(it, themeFramesCover = false))
        }
    }

    @Test fun theUsualScreenAndTheTurntableAreNotAnOverlay() {
        assertFalse(PlayerLayoutPolicy.drawsOverlay(PlayerLayout.DEFAULT))
        assertFalse(PlayerLayoutPolicy.drawsOverlay(PlayerLayout.TURNTABLE))
    }

    @Test fun everyOtherLayoutIsAnOverlay() {
        listOf(
            PlayerLayout.FLOW, PlayerLayout.POSTER, PlayerLayout.TIMELINE,
            PlayerLayout.LYRICS_STAGE, PlayerLayout.CLOCK, PlayerLayout.WHEEL,
        ).forEach { assertTrue(it.id, PlayerLayoutPolicy.drawsOverlay(it)) }
    }
}
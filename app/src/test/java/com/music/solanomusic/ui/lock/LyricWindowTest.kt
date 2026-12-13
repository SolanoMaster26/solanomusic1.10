package com.music.solanomusic.ui.lock

import com.music.solanomusic.data.lyrics.LyricLine
import org.junit.Assert.assertEquals
import org.junit.Test

class LyricWindowTest {
    private val lines = listOf(
        LyricLine(1_000, "one"),
        LyricLine(5_000, "two"),
        LyricLine(9_000, ""),          // instrumental gap
        LyricLine(12_000, "three"),
        LyricLine(15_000, "four"),
        LyricLine(18_000, "five"),
    )

    @Test fun beforeTheFirstLineNothingIsCurrent() {
        val w = lyricWindow(lines, 200)
        assertEquals(null, w.current); assertEquals(null, w.previous)
        assertEquals(listOf("one", "two"), w.next)
    }

    @Test fun midSongShowsPreviousCurrentAndNext() {
        val w = lyricWindow(lines, 5_500)
        assertEquals("one", w.previous); assertEquals("two", w.current)
        assertEquals(listOf("three", "four"), w.next)   // the gap is skipped
    }

    @Test fun duringAGapNothingIsCurrentButContextStays() {
        val w = lyricWindow(lines, 10_000)
        assertEquals(null, w.current); assertEquals("two", w.previous)
        assertEquals(listOf("three", "four"), w.next)
    }

    @Test fun lastLineHasNoNext() {
        val w = lyricWindow(lines, 99_000)
        assertEquals("five", w.current); assertEquals(emptyList<String>(), w.next)
    }

    @Test fun noLyricsGivesAnEmptyWindow() {
        assertEquals(LyricWindow(null, null, emptyList()), lyricWindow(emptyList(), 5_000))
    }
}

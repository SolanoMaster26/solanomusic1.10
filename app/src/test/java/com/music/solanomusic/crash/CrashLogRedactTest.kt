package com.music.solanomusic.crash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashLogRedactTest {

    @Test fun blanksCredentialsInAMessage() {
        val out = CrashLog.redact("java.io.IOException: Cookie: SAPISID=abcdef123456; other")
        assertFalse(out.contains("abcdef123456"))
        assertTrue(out.contains("<redacted>"))
    }

    @Test fun blanksQueryParameters() {
        val out = CrashLog.redact("failed https://x.test/p?id=1&token=SECRETVALUE&b=2")
        assertEquals("failed https://x.test/p?id=1&token=<redacted>&b=2", out)
    }

    @Test fun leavesAnOrdinaryTraceAlone() {
        val trace = "java.lang.NullPointerException\n\tat com.music.solanomusic.A.b(A.kt:12)"
        assertEquals(trace, CrashLog.redact(trace))
    }
}

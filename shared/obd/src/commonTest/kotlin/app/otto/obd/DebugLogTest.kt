package app.otto.obd

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DebugLogTest {
    @Test
    fun lineCarriesTheUtcTimeTheTagAndTheMessage() {
        val at = Instant.parse("2026-12-12T08:14:03.120Z")
        assertEquals("2026-12-12T08:14:03.120Z Otto/Elm > ATZ", logLine(at, LogTopic.Elm, "> ATZ"))
    }

    @Test
    fun lineBreaksInAReplyStayOnOneLogLine() {
        assertEquals("SEARCHING...\\r41 00 BE\\n", visible("SEARCHING...\r41 00 BE\n"))
    }
}

package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

class CallLogTest {
    private val clock = TestTimeSource()
    private val debug = mutableListOf<String>()
    private val log = CallLog(VoiceLog { debug += it }, clock)

    @Test
    fun aLineGoesToTheDebugLogAndIsKeptAtItsCallTime() {
        clock += 1_250.milliseconds
        log.write("first_audio after_last_word_ms=900")
        assertEquals(listOf("first_audio after_last_word_ms=900"), debug)
        assertEquals(listOf(LoggedLine(1_250.milliseconds, "first_audio after_last_word_ms=900")), log.lines())
    }

    @Test
    fun aDebugOnlyLineIsNotKeptAndARecordedLineSkipsTheDebugLog() {
        log.debugOnly("tool_args name=log_service args=item:given")
        log.record("""tool_args name=log_service args={"item":"wipers"}""")
        assertEquals(listOf("tool_args name=log_service args=item:given"), debug)
        assertEquals(listOf("""tool_args name=log_service args={"item":"wipers"}"""), log.lines().map { it.line })
    }

    @Test
    fun theLogKeepsTheFirstLinesUpToItsCapAndCutsLongLines() {
        repeat(CallLog.LINES + 5) { log.record("x".repeat(CallLog.LINE_CHARS + 20)) }
        assertEquals(CallLog.LINES, log.lines().size)
        assertEquals(CallLog.LINE_CHARS, log.lines().first().line.length)
    }
}

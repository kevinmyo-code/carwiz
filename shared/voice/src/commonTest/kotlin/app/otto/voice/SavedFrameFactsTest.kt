package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class SavedFrameFactsTest {
    private val nothingRemembered = Recall.Known.Nothing
    private val losAngeles = TimeZone.of("America/Los_Angeles")
    private val readAt = Instant.parse("2026-12-09T04:00:00Z")

    private fun value(name: String, value: Double, unit: String, decimals: Int = 0) = FrameValue(name, unit, decimals, Measured.Value(value))

    private fun unread(name: String, why: String) = FrameValue(name, "%", 1, Measured.Failed(why))

    private val whatTheEngineWasDoing = listOf(
        value("engine speed", 2150.0, "rpm"),
        value("vehicle speed", 44.0, "mph"),
        unread("engine load", "not asked"),
        value("coolant temperature", 194.0, "°F"),
        value("short term fuel trim bank 1", 2.34, "%", decimals = 1),
    )

    private fun frame(values: List<FrameValue>) =
        SavedFrame(StoredFrame.Frame("P0420", "Catalyst efficiency below threshold, bank 1", values, notInFrame = emptyList()), readAt)

    private fun factLines(saved: SavedFrame?): List<String> =
        OttoBrief.facts(gtiWithACatalystCode.copy(savedFrame = saved), obdLinkConnected, issuesNotLookedUp, nothingRemembered, Units.UsCustomary, losAngeles).lines()

    private fun frameLine(saved: SavedFrame?): String? = factLines(saved).singleOrNull { it.startsWith("- Saved freeze frame") }

    @Test
    fun ottoHearsTheSavedFrameAsASnapshotFromWhenTheCodeWasStored() {
        assertEquals(
            "- Saved freeze frame: when the car stored P0420, it recorded engine speed 2150 rpm, vehicle speed 44 mph, " +
                "coolant temperature 194 °F, short term fuel trim bank 1 2.3 %. Read in the scan on 2026-12-08, 3 days ago. " +
                "It is a snapshot from when the car stored P0420, not live data, so never say the car is doing this now.",
            frameLine(frame(whatTheEngineWasDoing)),
        )
    }

    @Test
    fun theFrameLineFollowsTheAdapterLine() {
        val lines = factLines(frame(whatTheEngineWasDoing))
        assertEquals(lines.indexOfFirst { it.startsWith("- OBD adapter:") } + 1, lines.indexOfFirst { it.startsWith("- Saved freeze frame") })
    }

    @Test
    fun aCarWithNoSavedFrameGetsNoFrameLine() {
        assertEquals(null, frameLine(null))
    }

    @Test
    fun aFrameWithNoValueReadGetsNoFrameLine() {
        assertEquals(null, frameLine(frame(listOf(unread("engine load", "not asked"), unread("fuel level", "timed out")))))
    }

    @Test
    fun theFrameLineGivesAtMostFiveValues() {
        val seven = (1..7).map { value("value $it", it.toDouble(), "V") }
        val line = checkNotNull(frameLine(frame(seven)))
        assertTrue("value 5 5 V." in line, line)
        assertTrue("value 6" !in line, line)
    }

    @Test
    fun theFrameLineDropsValuesToStayWithinItsCharacterCap() {
        val long = (1..5).map { value("oxygen sensor bank 2 sensor $it downstream of the catalyst", 0.45, "V", decimals = 2) }
        val line = checkNotNull(frameLine(frame(long)))
        assertTrue(line.length <= SavedFrameFacts.MOST_CHARS, "${line.length}: $line")
        assertTrue("sensor 2 downstream" in line, line)
        assertTrue("sensor 3 downstream" !in line, line)
        assertTrue(line.endsWith("doing this now."), line)
    }

    @Test
    fun aFrameWhoseCodeIsGoneSaysSo() {
        val line = checkNotNull(frameLine(frame(whatTheEngineWasDoing).copy(codeGone = true)))
        assertTrue("3 days ago. P0420 is no longer stored. It is a snapshot" in line, line)
        assertTrue(line.endsWith("doing this now."), line)
    }

    @Test
    fun theBriefAnswersWhatTheCarWasDoingFromTheSavedFrameWithNoAdapter() {
        val brief = OttoBrief.compose(BriefState(gtiWithACatalystCode.copy(savedFrame = frame(whatTheEngineWasDoing)), AdapterSeen.Before, Units.UsCustomary)).text
        assertTrue("When no adapter is connected and the car facts give a saved freeze frame" in brief, brief)
        assertTrue("do not say that live data is missing or offer to connect" in brief, brief)
    }
}

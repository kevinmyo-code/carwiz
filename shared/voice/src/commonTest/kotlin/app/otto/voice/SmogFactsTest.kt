package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.datetime.TimeZone

class SmogFactsTest {
    private fun smogLine(monitors: SmogMonitors?): String =
        OttoBrief.facts(gtiWithACatalystCode.copy(monitors = monitors), obdLinkConnected, "", Recall.Off, Units.UsCustomary, TimeZone.UTC)
            .lines().single { it.startsWith("- Smog check") }

    @Test
    fun everyMonitorCompleteIsToldWithoutPromisingAPass() {
        val line = smogLine(SmogMonitors(supported = 8, notComplete = emptyList(), engineLightOn = false))
        assertContains(line, "0 of 8 readiness monitors not complete in the last scan.")
        assertContains(line, "never promise a pass")
    }

    @Test
    fun theMonitorsNotCompleteAreNamed() {
        val line = smogLine(SmogMonitors(supported = 8, notComplete = listOf("catalyst", "evaporative system"), engineLightOn = false))
        assertContains(line, "2 of 8 readiness monitors not complete in the last scan: catalyst, evaporative system.")
    }

    @Test
    fun aLitCheckEngineLightIsToldOnlyWhenItIsLit() {
        val lit = "The check engine light is on, which usually fails a smog check."
        assertContains(smogLine(SmogMonitors(supported = 8, notComplete = emptyList(), engineLightOn = true)), lit)
        assertFalse(lit in smogLine(SmogMonitors(supported = 8, notComplete = emptyList(), engineLightOn = false)))
    }

    @Test
    fun monitorsNotReadNeverSoundReady() {
        assertEquals(
            "- Smog check: the readiness monitors were not read in the last scan, so you cannot tell whether the car is ready. Never say it is.",
            smogLine(null),
        )
    }

    @Test
    fun aCarThatReportsNoMonitorNeverSoundsReady() {
        assertEquals(
            "- Smog check: the car reports no readiness monitors, so you cannot tell whether it is ready. Never say it is.",
            smogLine(SmogMonitors(supported = 0, notComplete = emptyList(), engineLightOn = false)),
        )
    }
}

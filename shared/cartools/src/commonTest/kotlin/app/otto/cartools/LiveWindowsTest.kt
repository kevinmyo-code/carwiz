package app.otto.cartools

import app.otto.garage.CallLive
import app.otto.garage.LiveStatus
import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.obd.LivePid
import app.otto.obd.OxygenSensorLayout
import app.otto.voice.LiveState
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.time.TestTimeSource

class LiveWindowsTest {
    private val now = TestTimeSource().markNow()

    private fun notSupported(vararg supported: LivePid): List<String> {
        val live = CallLive(LiveStatus.Sampling(supported.toSet()), emptyMap(), OxygenSensorLayout.TwoBanksOfFour)
        return assertIs<LiveState.Sampling>(liveWindow(live, now, Units.UsCustomary, CarDetails.None).state).notSupported
    }

    @Test
    fun aReadingWithTwoPidsIsNamedOnceWhenTheCarAnswersNeither() {
        val names = notSupported(LivePid.EngineSpeed)
        assertEquals(names.distinct(), names)
        assertContains(names, "oxygen sensor bank 1 sensor 1 lambda")
    }

    @Test
    fun aReadingTheCarGivesThroughEitherOfItsPidsIsNotNamed() {
        listOf(LivePid.WidebandSensor1, LivePid.WidebandCurrentSensor1).forEach { pid ->
            val names = notSupported(pid)
            assertFalse("oxygen sensor bank 1 sensor 1 lambda" in names, "$pid $names")
            assertContains(names, "oxygen sensor bank 1 sensor 2 lambda")
        }
    }
}

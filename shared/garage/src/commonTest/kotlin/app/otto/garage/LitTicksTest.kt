package app.otto.garage

import kotlin.test.Test
import kotlin.test.assertEquals

class LitTicksTest {
    @Test
    fun allTicksLightOnlyWhenEveryMonitorIsReady() {
        assertEquals(7, MonitorCount(complete = 20, supported = 20).litTicks(7))
        assertEquals(6, MonitorCount(complete = 19, supported = 20).litTicks(7))
    }

    @Test
    fun oneReadyMonitorLightsAtLeastOneTick() {
        assertEquals(1, MonitorCount(complete = 1, supported = 20).litTicks(7))
    }

    @Test
    fun noReadyMonitorLightsNothing() {
        assertEquals(0, MonitorCount(complete = 0, supported = 20).litTicks(7))
        assertEquals(0, MonitorCount(complete = 0, supported = 0).litTicks(7))
    }
}

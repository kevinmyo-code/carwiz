package app.otto.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class LitTicksTest {
    @Test
    fun allTicksLightOnlyWhenEveryMonitorIsReady() {
        assertEquals(7, litTicks(complete = 20, supported = 20, ticks = 7))
        assertEquals(6, litTicks(complete = 19, supported = 20, ticks = 7))
    }

    @Test
    fun oneReadyMonitorLightsAtLeastOneTick() {
        assertEquals(1, litTicks(complete = 1, supported = 20, ticks = 7))
    }

    @Test
    fun noReadyMonitorLightsNothing() {
        assertEquals(0, litTicks(complete = 0, supported = 20, ticks = 7))
        assertEquals(0, litTicks(complete = 0, supported = 0, ticks = 7))
    }
}

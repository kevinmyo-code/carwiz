package app.otto.garage

import app.otto.model.Miles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ServiceIntervalTest {
    @Test
    fun anIntervalHoldsMilesMonthsOrBoth() {
        assertEquals(Miles(5_000), ServiceInterval.of(Miles(5_000), null)?.miles)
        assertEquals(6, ServiceInterval.of(null, 6)?.months)
        assertNotNull(ServiceInterval.of(Miles(5_000), 6))
    }

    @Test
    fun anIntervalWithNoBoundIsNoInterval() {
        assertNull(ServiceInterval.of(null, null))
    }

    @Test
    fun anIntervalOutsideASaneRangeIsNoInterval() {
        assertNull(ServiceInterval.of(Miles(99), 6))
        assertNull(ServiceInterval.of(Miles(100_001), null))
        assertNull(ServiceInterval.of(null, 0))
        assertNull(ServiceInterval.of(Miles(5_000), 121))
        assertNotNull(ServiceInterval.of(Miles(100), 1))
        assertNotNull(ServiceInterval.of(Miles(100_000), 120))
    }
}

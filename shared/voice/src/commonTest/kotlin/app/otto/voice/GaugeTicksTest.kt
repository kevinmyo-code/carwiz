package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class GaugeTicksTest {
    private val reading = GaugeReading.Read("92", "°C", "88", "96", fill = 0.5)

    @Test
    fun aGaugeLightsItsPlaceBetweenTheLowestAndHighestValues() {
        assertEquals(6, reading.lit(12))
        assertEquals(12, reading.copy(fill = 1.0).lit(12))
        assertEquals(0, reading.copy(fill = 0.0).lit(12))
    }
}

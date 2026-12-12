package app.otto.car

import app.otto.garage.CarId
import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.model.CriticalGap
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.voice.CarSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class FreshCarSnapshotsTest {
    private val start = Instant.parse("2026-12-12T10:00:00Z")
    private val reading = OdometerReading(Miles(64_000), start - 30.days + 2.hours)
    private val corolla = SavedCar(CarId("corolla"), "Corolla", null, emptyList(), odometer = reading)

    @Test
    fun anOdometerReadingThatTurnsOldWhileTheAppRunsReachesOttoAsStale() = runTest {
        val seen = mutableListOf<CarSnapshot>()
        val garage = MutableStateFlow<Garage?>(Garage(listOf(corolla), corolla.id))
        freshCarSnapshots(garage) { start + testScheduler.currentTime.milliseconds }.onEach { seen += it }.launchIn(backgroundScope)
        runCurrent()
        assertEquals(false, seen.last().staleOdometer())
        advanceTimeBy(3.hours)
        runCurrent()
        assertEquals(true, seen.last().staleOdometer())
        assertEquals(2, seen.size)
    }

    private fun CarSnapshot.staleOdometer() = CriticalGap.StaleOdometer(reading) in (this as CarSnapshot.NotScanned).setup.gaps
}

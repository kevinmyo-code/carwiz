package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.CriticalDetail
import app.otto.model.CriticalGap
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerReadings
import app.otto.model.OdometerSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days

class CarGapsTest {
    private val now = at(1_700_000_000)
    private val corolla = CarDetails("TOYOTA", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline)
    private val everyDetail = CriticalDetail.entries.map { CriticalGap.Missing(it) }

    private fun car(decode: VinDecode?, odometer: OdometerReading? = null) =
        SavedCar(CarId("corolla"), "Corolla", corollaVin, emptyList(), decode, OdometerReadings.of(odometer))

    @Test
    fun aDecodedCarWithARecentOdometerNeedsNothing() {
        val car = car(VinDecode.Decoded(corolla, warnings = emptySet()), OdometerReading(Miles(64_000), now - 2.days, OdometerSource.Told))
        assertEquals(emptyList(), car.criticalGaps(now))
    }

    @Test
    fun aDecodedCarWithoutAnOdometerNeedsOnlyTheOdometer() {
        val car = car(VinDecode.Decoded(corolla.copy(engine = null), warnings = emptySet()))
        assertEquals(listOf(CriticalGap.Missing(CriticalDetail.Engine), CriticalGap.Missing(CriticalDetail.Odometer)), car.criticalGaps(now))
    }

    @Test
    fun whatTheUserToldFillsWhatTheVinDidNotGive() {
        val car = car(VinDecode.UnknownVin, OdometerReading(Miles(64_000), now - 2.days, OdometerSource.Told))
            .copy(told = CarDetails("Toyota", "Corolla", 2018, null, Fuel.Gasoline))
        assertEquals(listOf(CriticalGap.Missing(CriticalDetail.Engine)), car.criticalGaps(now))
    }

    @Test
    fun whatTheUserToldCorrectsWhatTheVinDecodeFound() {
        val car = car(VinDecode.Decoded(corolla, warnings = emptySet())).copy(told = CarDetails(null, null, 2019, null, Fuel.Hybrid))
        assertEquals(CarDetails("TOYOTA", "Corolla", 2019, Engine.Combustion(1.8, 4), Fuel.Hybrid), car.details)
    }

    @Test
    fun aCarTheLookupCouldNotDecodeNeedsEveryDetail() {
        assertEquals(everyDetail, car(VinDecode.Failed(LookupProblem.Unreachable)).criticalGaps(now))
        assertEquals(everyDetail, car(VinDecode.UnknownVin).criticalGaps(now))
    }

    @Test
    fun aCarWhoseVinIsNotDecodedYetWaitsForTheDecodeBeforeAskingWhatItGives() {
        assertEquals(listOf(CriticalGap.Missing(CriticalDetail.Odometer)), car(decode = null).criticalGaps(now))
    }

    @Test
    fun aCarNeverReadHasTheVinDetailsItLacksToReadFirst() {
        val neverRead = car(decode = null).copy(vin = null, told = CarDetails("Ford", "F-150", 2016, null, null))
        assertEquals(listOf(CriticalDetail.Engine, CriticalDetail.Fuel), neverRead.readFirst(now))
    }

    @Test
    fun aCarReadWithoutAVinHasNothingToReadFirst() {
        val readWithoutVin = car(decode = null).copy(vin = null, scans = listOf(Scan(now, carScan())))
        assertEquals(emptyList(), readWithoutVin.readFirst(now))
    }

    @Test
    fun aCarWithNoVinNeedsEveryDetail() {
        assertEquals(everyDetail, car(decode = null).copy(vin = null).criticalGaps(now))
    }

    @Test
    fun aCarWithAVinHasNothingToReadFirst() {
        assertEquals(emptyList(), car(VinDecode.UnknownVin).readFirst(now))
    }

    @Test
    fun theDecodeLeavesOnlyWhatItLacksToAsk() {
        val waiting = car(decode = null).copy(told = CarDetails("Toyota", null, null, null, null))
        val decoded = waiting.copy(decode = VinDecode.Decoded(corolla.copy(fuel = null), warnings = emptySet()))
        assertEquals(listOf(CriticalGap.Missing(CriticalDetail.Fuel), CriticalGap.Missing(CriticalDetail.Odometer)), decoded.criticalGaps(now))
    }
}

package app.otto.voice

import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.CodeHistory
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.InLatestScan
import app.otto.model.ScanHistory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class ExpectedWordsTest {
    private val partWords = ExpectedWords.of(CarSnapshot.NoCar).words
    private val firstScan = Instant.parse("2026-11-02T08:00:00Z")
    private val thermostat = CarCode("P0128", "Coolant thermostat below regulating temperature")
    private val evap = CarCode("P0455", "Evaporative emission system leak detected, large leak")
    private val f150 = CarDetails("Ford", "F-150", 2018, Engine.Combustion(3.5, 6, code = "D35", name = "EcoBoost"), Fuel.Gasoline, Build(trim = "Lariat"))

    @Test
    fun withNoCarOttoStillListensForThePartsOfACar() {
        assertTrue("catalytic converter" in partWords)
        assertTrue("O2 sensor" in partWords)
        assertEquals(partWords.distinct(), partWords)
    }

    @Test
    fun aScannedCarPutsItsNamesThenItsCodesThenPastCodesAheadOfThePartWords() {
        val history = ScanHistory(
            scans = 2,
            first = firstScan,
            last = gtiWithACatalystCode.at,
            codes = listOf(
                CodeHistory(evap, firstScan, firstScan, cameBack = null, InLatestScan.NotPresent(since = gtiWithACatalystCode.at, monitorsReset = false)),
                CodeHistory(thermostat, firstScan, gtiWithACatalystCode.at, cameBack = null, InLatestScan.Present),
            ),
            odometer = null,
        )
        val car = gtiWithACatalystCode.copy(codes = listOf(thermostat), history = history, setup = gtiWithACatalystCode.setup.copy(details = f150))

        assertEquals(listOf("Ford", "F-150", "EcoBoost", "D35", "Lariat", "P0128", "P0455") + partWords, ExpectedWords.of(car).words)
    }

    @Test
    fun aGuestCarListensForTheCodesItsScanFound() {
        val scan = GuestScan(
            at = firstScan,
            vin = null,
            codes = listOf(evap),
            storedCodesRead = true,
            notRead = emptyList(),
            frame = StoredFrame.Unavailable("not read"),
            odometerKilometres = Measured.Failed("the car does not report its odometer"),
        )
        val guest = CarSnapshot.Guest(GuestCar(CarDetails("Chrysler", "Pacifica", 2019, null, null), GuestReason.Friend, scan))

        assertEquals(listOf("Chrysler", "Pacifica", "P0455") + partWords, ExpectedWords.of(guest).words)
    }

    @Test
    fun aCarNotScannedYetGivesOnlyItsNamesAndThePartWords() {
        assertEquals(listOf("Ford", "F-150", "EcoBoost", "D35", "Lariat") + partWords, ExpectedWords.of(gtiNotSetUp.copy(setup = gtiNotSetUp.setup.copy(details = f150))).words)
    }

    @Test
    fun blankAndRepeatedWordsAreDropped() {
        assertEquals(listOf("P0128", "EcoBoost"), ExpectedWords.of(listOf(" P0128 ", "", "EcoBoost", "P0128", "  ")).words)
    }
}

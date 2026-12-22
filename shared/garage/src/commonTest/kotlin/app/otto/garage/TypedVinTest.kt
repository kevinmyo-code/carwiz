package app.otto.garage

import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Vin
import app.otto.obd.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class TypedVinTest {
    private val jeep = CarId("jeep")
    private val sedan = CarId("sedan")
    private val typo = Vin.parse("2T1BURHE0JC000007")!!
    private val scanWithoutVin = scan(1_700_000_000)
    private val garage = Garage().add(sedan, "Sedan", civicVin).add(jeep, "Old Jeep", scans = listOf(scanWithoutVin))
    private val corolla = VinDecode.Decoded(CarDetails("Toyota", "Corolla", 2018, Engine.Combustion(1.8, 4), Fuel.Gasoline, Build(horsepower = 132)), warnings = emptySet())

    private val Garage.jeep: SavedCar get() = car(this@TypedVinTest.jeep)!!

    private fun Garage.scanned(vin: Vin?, target: FilingTarget? = FilingTarget.UserPicked(this@TypedVinTest.jeep)): Received =
        receive(scan(1_700_100_000, carScan(vin = vin)), target)

    @Test
    fun aTypedVinIsReadInAnyCaseAndSavedOnThatCarOnly() {
        assertEquals(TypedVin.Ready(corollaVin), garage.readTypedVin(jeep, " 2t1burhe0jc000001 "))
        val typed = garage.typeVin(jeep, " 2t1burhe0jc000001 ")
        assertEquals(listOf(civicVin, corollaVin), typed.cars.map(SavedCar::vin))
    }

    @Test
    fun textThatIsNotAVinAndAVinOnAnotherCarAreRefused() {
        val refused = mapOf("" to TypedVin.Empty, "2T1BURHE0JC00000O" to TypedVin.NotAVin, "2T1BURHE0JC0000" to TypedVin.NotAVin, "19xfc2f59ge000002" to TypedVin.InGarage)
        refused.forEach { (text, why) ->
            assertEquals(why, garage.readTypedVin(jeep, text))
            assertEquals(garage, garage.typeVin(jeep, text))
        }
    }

    @Test
    fun anotherVinDropsTheDecodeAndTheToldMarkAndTheSameVinKeepsThem() {
        val told = garage.typeVin(jeep, typo.value).decoded(jeep, typo, corolla).buildFactsTold(jeep, at(1_700_000_100))
        assertEquals(told, told.typeVin(jeep, typo.value))
        val corrected = told.typeVin(jeep, corollaVin.value)
        assertEquals(null, corrected.jeep.decode)
        assertNotNull(corrected.decoded(jeep, corollaVin, corolla).jeep.buildFactsToTell())
    }

    @Test
    fun aVinTheCarReportedCannotBeTypedOver() {
        val reported = assertIs<Received.Saved>(garage.scanned(corollaVin)).garage
        assertEquals(VinSource.Car, reported.jeep.vinSource)
        assertEquals(reported, reported.typeVin(jeep, typo.value))
    }

    @Test
    fun aTypedVinIsTheUsersUntilAScanReadsTheSameOne() {
        assertEquals(null, garage.jeep.vinSource)
        assertEquals(VinSource.User, garage.car(sedan)?.vinSource)
        val typed = garage.typeVin(jeep, corollaVin.value)
        assertEquals(VinSource.User, typed.jeep.vinSource)
        assertEquals(VinSource.User, assertIs<Received.Saved>(typed.scanned(vin = null)).garage.jeep.vinSource)
        assertEquals(VinSource.Car, assertIs<Received.Saved>(typed.scanned(corollaVin)).garage.jeep.vinSource)
    }

    @Test
    fun aTypedVinIsNeverWrittenIntoAScan() {
        val typed = garage.typeVin(jeep, corollaVin.value)
        val scanned = assertIs<Received.Saved>(typed.scanned(vin = null)).garage
        assertEquals(listOf(null, null), scanned.jeep.scans.map(Scan::vin))
    }

    @Test
    fun anAutomaticScanThatChangesNothingButTheVinStillShowsTheCarReportedIt() {
        val typed = garage.typeVin(jeep, corollaVin.value)
        val refreshed = typed.refresh(scan(1_700_100_000, scanWithoutVin.reads.copy(vin = Reading.Read(corollaVin))), onAdapter = jeep)
        assertEquals(VinSource.Car, refreshed.jeep.vinSource)
    }

    @Test
    fun aTypoIsCorrectedOnTheCarAndTheNextScanOfItsRealVinLands() {
        val mistyped = garage.typeVin(jeep, typo.value)
        assertIs<Received.UnknownCar>(mistyped.scanned(corollaVin))
        val corrected = mistyped.typeVin(jeep, corollaVin.value)
        val landed = assertIs<Received.Saved>(corrected.scanned(corollaVin, target = null))
        assertEquals(jeep, landed.car)
        assertEquals(VinSource.Car, landed.garage.jeep.vinSource)
    }

    private fun TestScope.decoding(phone: SavedGarage) = backgroundScope.launch { VinDecoding(phone, { corolla }).run() }

    @Test
    fun aVinTypedOnOnePhoneReachesTheOtherAndIsDecodedThere() = runTest {
        val here = SyncedPhone().holds(garage)
        val there = SyncedPhone()
        there.take(here.parts())
        decoding(there.saved)
        listOf(typo, corollaVin).forEach { vin ->
            here.saved.update { it.typeVin(jeep, vin.value) }
            there.take(here.parts())
            runCurrent()
            val car = there.garage().jeep
            assertEquals(vin to corolla, car.vin to car.decode)
            assertEquals(VinSource.User, car.vinSource)
            assertNotNull(car.buildFactsToTell())
            there.saved.update { it.buildFactsTold(jeep, at(1_700_000_100)) }
        }
    }
}

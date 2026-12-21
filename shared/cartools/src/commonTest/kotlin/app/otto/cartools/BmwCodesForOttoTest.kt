package app.otto.cartools

import app.otto.garage.Garage
import app.otto.garage.SavedCar
import app.otto.garage.Scan
import app.otto.garage.SelectedCar
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.CarId
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.obd.BmwCode
import app.otto.obd.BmwFault
import app.otto.obd.BmwFaultService
import app.otto.obd.BmwFaults
import app.otto.obd.CarScan
import app.otto.obd.Reading
import app.otto.voice.BmwEngineCodes
import app.otto.voice.CarCode
import app.otto.voice.CarSnapshot
import app.otto.voice.MeaningSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class BmwCodesForOttoTest {
    private val scannedAt = Instant.parse("2026-12-20T09:00:00Z")

    private val e90 = CarDetails("BMW", "328i", 2011, Engine.Combustion(3.0, 6), Fuel.Gasoline)
    private val f30 = CarDetails("BMW", "330i", 2018, Engine.Combustion(2.0, 4), Fuel.Gasoline)

    private fun bmwCodes(read: Reading<BmwFaults>?, details: CarDetails = e90): BmwEngineCodes? {
        val reads = CarScan(Reading.NotRead.NoData, Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.Read(emptyList()), Reading.NotRead.NoData, null, bmwEngine = read)
        val car = SavedCar(CarId("car"), "Car", null, listOf(Scan(scannedAt, reads)), decode = VinDecode.Decoded(details, warnings = emptySet()))
        val snapshot = carSnapshot(Garage(listOf(car), SelectedCar.Own(car.id)), scannedAt, Units.UsCustomary)
        return assertIs<CarSnapshot.Scanned>(snapshot).bmwCodes
    }

    private fun fault(code: String, status: Int) = BmwFault(BmwCode.parse(code)!!, status)

    @Test
    fun aBulletinCodeCarriesItsMeaningAndTheBulletin() {
        val read = Reading.Read(BmwFaults.Read(BmwFaultService.Kwp2000, listOf(fault("2A82", 0x24))))
        val code = assertIs<BmwEngineCodes.Read>(bmwCodes(read)).codes.single()
        assertEquals("2A82", code.code)
        assertEquals(MeaningSource.MakerBulletin, code.source)
        assertTrue(code.meaning.startsWith("intake VANOS failed the engine computer's cam timing test"), code.meaning)
        assertTrue("SI B12 14 12" in code.meaning && "VANOS gear can loosen or break" in code.meaning, code.meaning)
    }

    @Test
    fun anFSeriesCodeFromTheSameBulletinCarriesTheSameMeaningAndSaysWhenItFailsNow() {
        val read = Reading.Read(BmwFaults.Read(BmwFaultService.Uds, listOf(fault("130108", 0x09))))
        val code = assertIs<BmwEngineCodes.Read>(bmwCodes(read)).codes.single()
        assertTrue(code.meaning.startsWith("intake VANOS did not reach the cam position the engine computer asked for; failing at the time of the scan"), code.meaning)
    }

    @Test
    fun aB48NeverHearsWhatABulletinForOlderEnginesFound() {
        val read = Reading.Read(BmwFaults.Read(BmwFaultService.Uds, listOf(fault("130108", 0x08), fault("164020", 0x08))))
        val (vanos, camSensor) = assertIs<BmwEngineCodes.Read>(bmwCodes(read, f30)).codes
        assertTrue("SI B12 08 18" in vanos.meaning && "software update" in vanos.meaning, vanos.meaning)
        assertTrue("intake camshaft sensor signal too high" in camSensor.meaning && "SI B12 14 12" in camSensor.meaning, camSensor.meaning)
        assertTrue("bolts" !in vanos.meaning + camSensor.meaning, vanos.meaning + camSensor.meaning)
    }

    @Test
    fun aCodeNotInTheListIsAMakerCodeOttoIdentifiesFromItsOwnKnowledge() {
        val read = Reading.Read(BmwFaults.Read(BmwFaultService.Kwp2000, listOf(fault("29E0", 0x20))))
        assertEquals(
            BmwEngineCodes.Read(listOf(CarCode("29E0", "BMW engine computer code, not in the app's list", source = MeaningSource.MakerUnknown))),
            bmwCodes(read),
        )
    }

    @Test
    fun anAdapterThatCannotAddressTheEngineComputerIsSaidAsNotRead() {
        val codes = assertIs<BmwEngineCodes.NotRead>(bmwCodes(Reading.Read(BmwFaults.AdapterCannotAddress)))
        assertTrue("adapter cannot" in codes.why, codes.why)
    }

    @Test
    fun aScanWithNoBmwReadGivesOttoNoBmwLine() {
        assertNull(bmwCodes(null))
    }
}

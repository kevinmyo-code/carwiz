package app.otto.cartools

import app.otto.garage.DiagnosisState
import app.otto.garage.Fix
import app.otto.garage.FixSource
import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.garage.TextFile
import app.otto.garage.diagnosed
import app.otto.model.CarId
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.RepairKind
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.voice.CallDiagnosis
import app.otto.voice.CarSnapshot
import app.otto.voice.FixLink
import app.otto.voice.NumberedEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class GarageFixLinkTest {
    private val now = Instant.parse("2027-01-10T15:00:00Z")
    private val civic = CarId("civic")
    private val lean = setOf(DtcCode.parse("P0174")!!, DtcCode.parse("P0171")!!)
    private val ranked = listOf(RepairKind.VacuumLeak, RepairKind.FrontOxygenSensor)
    private val o2Sensor = ServiceEntry(ServiceWork.Described.of("replaced the front O2 sensor")!!, DoneWhen.On(LocalDate(2027, 1, 10)), null, EntrySource.Call)
    private val file = object : TextFile {
        var text: String? = null

        override suspend fun read() = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }
    private val garage = SavedGarage(GarageStore(file, setAside = {}))
    private val book = GarageMaintenanceBook(garage, now = { now }, zone = { TimeZone.UTC })

    private suspend fun diagnosedAndLogged() {
        garage.update { it.add(civic, "Civic").diagnosed(civic, now, lean, ranked) }
        book.log(o2Sensor)
    }

    private suspend fun reloaded() = GarageStore(file, setAside = {}).load().garage.car(civic)!!

    @Test
    fun theCallSeesEachOpenDiagnosisWithItsCodesInOrder() = runTest {
        diagnosedAndLogged()
        val car = carSnapshot(garage.load(), now, Units.UsCustomary) as CarSnapshot.NotScanned
        assertEquals(listOf(CallDiagnosis(listOf("P0171", "P0174"), ranked)), car.setup.openCodedDiagnoses)
    }

    @Test
    fun aLinkedFixIsSavedAndTheDiagnosisLeavesTheCall() = runTest {
        diagnosedAndLogged()
        assertEquals(FixLink.Saved, book.linkFix(NumberedEntry(0, o2Sensor), "P0174", RepairKind.FrontOxygenSensor))
        assertEquals(DiagnosisState.Fixed(Fix(FixSource.Logged(o2Sensor, now), RepairKind.FrontOxygenSensor)), reloaded().diagnoses.single().state)
        assertEquals(emptyList(), (carSnapshot(garage.load(), now, Units.UsCustomary) as CarSnapshot.NotScanned).setup.openCodedDiagnoses)
    }

    @Test
    fun aCodeWithNoOpenDiagnosisOrAMovedEntryLinksNothing() = runTest {
        diagnosedAndLogged()
        assertEquals(FixLink.NotOpen, book.linkFix(NumberedEntry(0, o2Sensor), "P0420", RepairKind.Catalyst))
        assertEquals(FixLink.Moved, book.linkFix(NumberedEntry(1, o2Sensor), "P0171", RepairKind.FrontOxygenSensor))
        assertEquals(DiagnosisState.Open, reloaded().diagnoses.single().state)
    }
}

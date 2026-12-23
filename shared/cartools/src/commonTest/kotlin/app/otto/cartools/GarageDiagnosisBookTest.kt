package app.otto.cartools

import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.garage.TextFile
import app.otto.model.CarId
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import app.otto.model.Units
import app.otto.voice.CallDiagnosis
import app.otto.voice.CarSnapshot
import app.otto.voice.RepairAnswer
import app.otto.voice.RepairCase
import app.otto.voice.RepairDone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class GarageDiagnosisBookTest {
    private val file = object : TextFile {
        var text: String? = null

        override suspend fun read() = text

        override suspend fun write(text: String) {
            this.text = text
        }
    }
    private val civic = CarId("civic")
    private val call = Instant.parse("2026-12-15T17:00:00Z")
    private val lean = CallDiagnosis(listOf("P0171", "P0174"), listOf(RepairKind.VacuumLeak, RepairKind.MafSensor))

    private fun garage() = SavedGarage(GarageStore(file, setAside = {}))

    @Test
    fun aDiagnosisIsSavedOnItsCarAndStaysAfterARestart() = runTest {
        garage().update { it.add(civic, "Civic") }
        GarageDiagnosisBook(garage()).save(civic, call, lean, "0.9.0")
        val saved = garage().load().car(civic)!!.diagnoses.single()
        assertEquals(listOf("P0171", "P0174"), saved.codes.map { it.value })
        assertEquals(listOf(RepairKind.VacuumLeak, RepairKind.MafSensor), saved.kinds)
        assertEquals(call, saved.call)
        assertEquals("0.9.0", saved.appVersion)
    }

    @Test
    fun aDiagnosisForACarNoLongerInTheGarageIsDropped() = runTest {
        garage().update { it.add(CarId("gti"), "GTI") }
        GarageDiagnosisBook(garage()).save(civic, call, lean, "0.9.0")
        assertEquals(listOf(emptyList()), garage().load().cars.map { it.diagnoses })
    }

    private val leak = CallDiagnosis(emptyList(), listOf(RepairKind.OilPanGasket), Symptom.Leak)

    private suspend fun booked(): Pair<SavedGarage, GarageDiagnosisBook> {
        val garage = garage().apply { update { it.add(civic, "Civic") } }
        val book = GarageDiagnosisBook(garage)
        book.save(civic, call, lean, "0.9.0")
        book.save(civic, call + 1.days, leak, "0.9.0")
        return garage to book
    }

    private fun SavedGarage.askedNow(now: Instant) = (carSnapshot(garage.value, now, Units.UsCustomary) as CarSnapshot.NotScanned).setup.repairToAsk

    @Test
    fun aCallSeesTheUnsettledCasesFromBeforeIt() = runTest {
        val (_, book) = booked()
        assertEquals(listOf(RepairCase(call, lean)), book.casesBefore(civic, call + 1.days))
        assertEquals(listOf(RepairCase(call, lean), RepairCase(call + 1.days, leak)), book.casesBefore(civic, call + 2.days))
        assertEquals(emptyList(), book.casesBefore(CarId("gti"), call + 2.days))
    }

    @Test
    fun anAnsweredRepairIsAskedAboutOnALaterCallUntilTheDriverSettlesIt() = runTest {
        val (garage, book) = booked()
        val repairCall = call + 2.days
        book.answered(civic, repairCall, RepairAnswer(RepairCase(call + 1.days, leak), RepairKind.OilPanGasket, RepairWorked.NotSure))
        val later = repairCall + 8.days
        assertEquals(RepairDone(RepairKind.OilPanGasket, Symptom.Leak), garage.askedNow(later))
        val asked = book.casesBefore(civic, later).single { it.toAsk }
        assertEquals(RepairCase(call + 1.days, leak, RepairKind.OilPanGasket, toAsk = true), asked)

        book.asked(civic, later, asked)
        assertEquals(null, garage.askedNow(later + 1.days))
        book.answered(civic, later, RepairAnswer(asked, RepairKind.OilPanGasket, RepairWorked.Yes))
        assertEquals(listOf(RepairCase(call, lean)), book.casesBefore(civic, later + 1.days))
        assertEquals(null, garage.askedNow(later + 30.days))
    }
}

package app.otto.cartools

import app.otto.garage.GarageStore
import app.otto.garage.SavedGarage
import app.otto.garage.TextFile
import app.otto.model.CarId
import app.otto.model.RepairKind
import app.otto.voice.CallDiagnosis
import kotlin.test.Test
import kotlin.test.assertEquals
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
        GarageDiagnosisBook(garage()).save(civic, call, lean)
        val saved = garage().load().car(civic)!!.diagnoses.single()
        assertEquals(listOf("P0171", "P0174"), saved.codes.map { it.value })
        assertEquals(listOf(RepairKind.VacuumLeak, RepairKind.MafSensor), saved.kinds)
        assertEquals(call, saved.call)
    }

    @Test
    fun aDiagnosisForACarNoLongerInTheGarageIsDropped() = runTest {
        garage().update { it.add(CarId("gti"), "GTI") }
        GarageDiagnosisBook(garage()).save(civic, call, lean)
        assertEquals(listOf(emptyList()), garage().load().cars.map { it.diagnoses })
    }
}

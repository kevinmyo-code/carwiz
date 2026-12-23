package app.otto.garage

import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.OdometerReading
import app.otto.model.OdometerSource
import app.otto.model.RepairKind
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class DiagnosisStoreTest {
    private val file = MemoryFile()
    private val kept = KeptCopies()
    private val store = GarageStore(file, kept)
    private val civic = CarId("civic")
    private val gti = CarId("gti")
    private val lean = setOf(code("P0171"))
    private val leanKinds = listOf(RepairKind.VacuumLeak, RepairKind.MafSensor, RepairKind.FuelPressure)

    private fun code(text: String) = DtcCode.parse(text)!!

    private fun garage() = Garage().add(civic, "Civic").add(gti, "GTI").readOdometer(civic, OdometerReading(Miles(84_210), at(1_799_000_000), OdometerSource.Told))

    private fun Garage.diagnosesOf(id: CarId) = car(id)!!.diagnoses

    @Test
    fun aDiagnosisKeepsTheCallTheVersionTheMileageAndTheRankedKindsAndComesBackAfterARestart() = runTest {
        val garage = garage().diagnosed(civic, at(1_800_000_000), lean, leanKinds, appVersion = "0.9.0")
        val evidence = CaseEvidence(CaseSnapshot(at(1_800_000_000)))
        assertEquals(listOf(Diagnosis(at(1_800_000_000), Miles(84_210), lean, leanKinds, DiagnosisState.Open, evidence = evidence, appVersion = "0.9.0")), garage.diagnosesOf(civic))
        store.save(garage)
        assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, kept).load())
    }

    @Test
    fun aCarWithNoMileageKeepsADiagnosisWithNoMiles() {
        val garage = garage().diagnosed(gti, at(1_800_000_000), lean, leanKinds)
        assertEquals(null, garage.diagnosesOf(gti).single().miles)
        assertEquals(emptyList(), garage.diagnosesOf(civic))
    }

    @Test
    fun aNewDiagnosisReplacesTheOpenOneForTheSameCodesAndStacksOnOtherCodes() {
        val misfire = setOf(code("P0302"))
        val garage = garage()
            .diagnosed(civic, at(1_800_000_000), lean, leanKinds)
            .diagnosed(civic, at(1_800_100_000), misfire, listOf(RepairKind.IgnitionCoil))
            .diagnosed(civic, at(1_800_200_000), lean, listOf(RepairKind.MafSensor))
        assertEquals(
            listOf(misfire to at(1_800_100_000), lean to at(1_800_200_000)),
            garage.diagnosesOf(civic).map { it.codes to it.call },
        )
        assertEquals(listOf(RepairKind.MafSensor), garage.diagnosesOf(civic).last().kinds)
    }

    @Test
    fun aCarKeepsOnlyItsNewestDiagnoses() {
        val garage = (0 until Diagnosis.MOST_PER_CAR + 3).fold(garage()) { garage, n ->
            garage.diagnosed(civic, at(1_800_000_000L + n), setOf(code("P03" + n.toString().padStart(2, '0'))), listOf(RepairKind.SparkPlugs))
        }
        assertEquals((3 until Diagnosis.MOST_PER_CAR + 3).map { at(1_800_000_000L + it) }, garage.diagnosesOf(civic).map { it.call })
    }

    @Test
    fun deletingTheCarDeletesItsDiagnoses() = runTest {
        store.save(garage().diagnosed(civic, at(1_800_000_000), lean, leanKinds).delete(civic))
        assertEquals(listOf(emptyList()), GarageStore(file, kept).load().garage.cars.map { it.diagnoses })
    }

    @Test
    fun aGarageFileSavedBeforeDiagnosesLoadsWithNone() = runTest {
        file.text = """{"cars":[{"id":"civic","name":"Civic"}],"selected":"civic"}"""
        val load = store.load()
        assertEquals(emptyList(), load.problems)
        assertEquals(emptyList(), load.garage.cars.single().diagnoses)
    }

    @Test
    fun aGarbledDiagnosisIsNamedAsAProblemAndTheOldFileKept() = runTest {
        val diagnoses = """[{"call":1,"codes":["P0171"],"kinds":["flux_capacitor"],"state":"Open"}]"""
        val text = """{"cars":[{"id":"a","name":"Civic","diagnoses":$diagnoses}]}"""
        file.text = text
        val load = store.load()
        assertEquals(listOf(GarageProblem.DetailsNotRead("Civic", diagnoses)), load.problems)
        assertEquals(emptyList(), load.garage.cars.single().diagnoses)
        assertEquals(listOf(text), kept.texts)
    }
}

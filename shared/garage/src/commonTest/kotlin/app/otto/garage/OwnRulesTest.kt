package app.otto.garage

import app.otto.model.RepairKind
import app.otto.model.Symptom
import app.otto.obd.DtcCode
import app.otto.sync.partKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class OwnRulesTest {
    private val lean = setOf(dtc("P0171"))
    private val misfire = setOf(dtc("P0302"))

    private fun diagnosis(call: Long, codes: Set<DtcCode>, state: DiagnosisState = DiagnosisState.Open, symptom: Symptom? = null) =
        Diagnosis(ms(call), null, codes, listOf(RepairKind.VacuumLeak), state, symptom)

    private suspend fun leftOf(vararg diagnoses: Diagnosis): List<Diagnosis> {
        val phone = SyncedPhone().holds(Garage(listOf(bareCar.copy(diagnoses = diagnoses.toList()))))
        phone.take()
        return phone.garage().cars.single().diagnoses
    }

    @Test
    fun anOpenDiagnosisGoesOnlyWhenALaterOneNamesTheSameCodes() = runTest {
        val first = diagnosis(1, lean)
        val second = diagnosis(2, lean)
        val other = diagnosis(3, misfire)
        val both = diagnosis(4, lean + misfire)
        assertEquals(listOf(second, other, both), leftOf(first, second, other, both))
        val fixed = diagnosis(2, lean, DiagnosisState.Fixed(oilFix))
        assertEquals(listOf(fixed), leftOf(first, fixed))
        assertEquals(listOf(fixed, diagnosis(3, lean)), leftOf(fixed, diagnosis(3, lean)))
        val leak = diagnosis(5, emptySet(), symptom = Symptom.Leak)
        val noise = diagnosis(6, emptySet(), symptom = Symptom.Noise)
        val laterLeak = diagnosis(7, emptySet(), symptom = Symptom.Leak)
        assertEquals(listOf(noise, laterLeak), leftOf(leak, noise, laterLeak))
    }

    @Test
    fun anEarlierCallThatIsReadLateDoesNotReplaceTheDiagnosisOfALaterCall() {
        fun Garage.hears(call: Long) = diagnosed(bareCar.id, ms(call), lean, listOf(RepairKind.VacuumLeak))
        assertEquals(listOf(ms(2)), Garage(listOf(bareCar)).hears(2).hears(1).cars.single().diagnoses.map { it.call })
    }

    @Test
    fun aDiagnosisThatOpensAgainGoesWhenALaterOneNamesTheSameCodes() {
        val car = bareCar.copy(maintenance = MaintenanceLog(listOf(oilOnADay)))
        val fixed = diagnosis(1, lean, DiagnosisState.Fixed(Fix(FixSource.Logged(oilOnADay), RepairKind.VacuumLeak)))
        val later = diagnosis(2, lean)
        fun afterTheEntryGoes(vararg diagnoses: Diagnosis) =
            Garage(listOf(car.copy(diagnoses = diagnoses.toList()))).deleteService(car.id, oilOnADay).cars.single().diagnoses
        assertEquals(listOf(later), afterTheEntryGoes(fixed, later))
        assertEquals(listOf(diagnosis(1, lean)), afterTheEntryGoes(fixed))
    }

    @Test
    fun aLoggedServiceEndsThatTheUserDoesNotKnowItWhateverCameFirst() = runTest {
        val item = checkNotNull(oilOnADay.listedItem)
        val notKnown = Garage(listOf(bareCar)).serviceNotKnown(bareCar.id, item, ms(1))
        val arrived = SyncedPhone().holds(Garage(listOf(bareCar.copy(maintenance = MaintenanceLog(listOf(oilOnADay), notKnown = mapOf(item to ms(1)))))))
        arrived.take()
        val garages = mapOf(
            "logged after" to notKnown.logService(bareCar.id, oilOnADay),
            "logged before" to Garage(listOf(bareCar)).logService(bareCar.id, oilOnADay).serviceNotKnown(bareCar.id, item, ms(1)),
            "logged on the other phone" to arrived.garage(),
        )
        garages.forEach { (name, garage) ->
            assertEquals(emptyMap(), garage.cars.single().maintenance.notKnown, name)
            assertTrue(item in garage.deleteService(bareCar.id, oilOnADay).cars.single().maintenance.quickCheck(ms(2)), name)
        }
        assertFalse(item in notKnown.cars.single().maintenance.quickCheck(ms(2)))
    }

    @Test
    fun anEditOutlivesADeleteOnlyForAPartThatNoUserCanDelete() {
        val synced = SyncedPhone().synced
        listOf(arrayOf("diagnosis", "9"), arrayOf("notKnown", "Fuel"), arrayOf("serviceNotKnown", "OilChange"))
            .forEach { names -> assertTrue(synced.editOutlivesDelete(carKey("civic", *names)), names.first()) }
        val deletable = listOf(
            arrayOf("name"), arrayOf("told", "make"), arrayOf("odometer", "told"), arrayOf("odometer", "car"), arrayOf("interval", "OilChange"), arrayOf("quickCheck"),
            arrayOf("entry", "{}"), arrayOf("scan", "9"), arrayOf("clear", "9"), arrayOf("somethingNew"),
        )
        deletable.forEach { names -> assertFalse(synced.editOutlivesDelete(carKey("civic", *names)), names.first()) }
        listOf(carKey("civic"), partKey("introduced")).forEach { key -> assertFalse(synced.editOutlivesDelete(key), key.toString()) }
    }
}

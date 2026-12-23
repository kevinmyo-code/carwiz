package app.otto.graph

import app.otto.garage.DiagnosisState
import app.otto.garage.FixSource
import app.otto.garage.diagnosed
import app.otto.model.CarId
import app.otto.model.Miles
import app.otto.model.RepairKind
import app.otto.model.ServiceWork
import app.otto.model.Vin
import app.otto.obd.DtcCode
import app.otto.voice.OttoTool
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Clock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ServicesToldOnACallTest {
    private val gti = CarId("gti")
    private val vin = Vin.parse("2T1BURHE0JC000001")!!
    private val misfire = DtcCode.parse("P0301")!!

    private suspend fun TestScope.onACall(): CallPhone {
        val phone = CallPhone(this, FakeCar(vin, "03" to "43010301"))
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(gti, "GTI", vin).select(gti).diagnosed(gti, Clock.System.now(), setOf(misfire), listOf(RepairKind.IgnitionCoil)) }
        phone.call()
        return phone
    }

    private suspend fun CallPhone.gti() = graph.garage.load().car(gti)!!

    @Test
    fun theFixIsLinkedToTheRepairNotToTheOilChangeLoggedAfterIt() = runTest {
        val phone = onACall()
        phone.toolAnswer(OttoTool.LogService, "item" to "other", "work" to "replaced the ignition coil", "months_ago" to "0")
        phone.toolAnswer(OttoTool.LogService, "item" to "oil_change", "months_ago" to "0")
        phone.toolAnswer(OttoTool.LinkFix, "code" to "P0301", "kind" to "ignition_coil", saying = "Yes, the coil was for that.")
        val fixed = assertIs<DiagnosisState.Fixed>(phone.gti().diagnoses.single().state)
        assertEquals<ServiceWork?>(ServiceWork.Described.of("replaced the ignition coil"), assertIs<FixSource.Logged>(fixed.fix.source).entry.work)
    }

    @Test
    fun aMileageTooHighForTheCarIsReadBackBeforeACorrectionSavesIt() = runTest {
        val phone = onACall()
        phone.toolAnswer(OttoTool.LogService, "item" to "oil_change", "months_ago" to "0", "mileage_kilometres" to "85000")
        val told = phone.toolAnswer(OttoTool.EditService, "entry" to "1", "mileage_kilometres" to "855000", saying = "No, it was 85,500.")
        assertContains(told, "Not saved yet")
        assertEquals(Miles(52_817), phone.gti().odometers.current?.miles)
        phone.toolAnswer(OttoTool.EditService, "entry" to "1", "mileage_kilometres" to "85500", saying = "No, 85,500.")
        assertEquals(Miles(53_127), phone.gti().odometers.current?.miles)
    }
}

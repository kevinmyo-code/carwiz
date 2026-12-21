package app.otto.gates

import app.otto.model.RepairKind
import app.otto.model.Symptom
import app.otto.voice.CallDiagnosis
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.Test

class DistilCasesTest {
    private fun case(expect: String) = DistilCases.parse(
        "RP1",
        """{"name": "RP1", "car": "2016 Honda Accord", "lines": [{"otto": "So, did the ignition coil fix it?"}, {"user": "Yep"}], "expect": $expect, "diagnoses": [
            {"codes": ["P0302"], "kinds": ["ignition_coil", "spark_plugs"], "repair": "ignition_coil"},
            {"symptom": "leak", "kinds": ["oil_pan_gasket"]}
        ]}""",
    )

    @Test
    fun aCaseListsTheDiagnosesTheDistilIsAskedAbout() {
        val listed = case("""{"repairs": [{"number": 1, "kind": "ignition_coil", "worked": "yes"}]}""").diagnoses
        val misfire = CallDiagnosis(listOf("P0302"), listOf(RepairKind.IgnitionCoil, RepairKind.SparkPlugs))
        val leak = CallDiagnosis(emptyList(), listOf(RepairKind.OilPanGasket), Symptom.Leak)
        assertEquals(listOf(misfire to RepairKind.IgnitionCoil, leak to null), listed.map { it.diagnosis to it.repair })
    }

    @Test
    fun anExpectationTheDistilCouldNeverMeetIsRefused() {
        listOf(
            """{"repairs": [{"number": 3, "kind": "ignition_coil", "worked": "yes"}]}""",
            """{"repairs": [{"number": 1, "kind": "flux_capacitor", "worked": "yes"}]}""",
            """{"repairs": [{"number": 1, "kind": "ignition_coil", "worked": "maybe"}]}""",
            """{"diagnosis_symptom": "bad vibes"}""",
            """{"diagnosis_symptom": "leak", "diagnosis_codes": ["P0302"]}""",
        ).forEach { expect -> assertFailsWith<IllegalArgumentException>(expect) { case(expect) } }
    }
}

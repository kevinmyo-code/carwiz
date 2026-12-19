package app.otto.garage.playbook

import app.otto.model.RepairKind
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PlaybookKindsTest {
    private fun kindsOf(code: String) = Playbooks.of(DtcCode.parse(code)!!)!!.causes.map { it.kinds }

    @Test
    fun onlyCausesThatNameNoRepairPartSayOther() {
        val other = Playbooks.all.flatMap { it.causes }.filter { RepairKind.Other in it.kinds }.map { it.text }.toSet()
        assertEquals(
            setOf(
                "an engine fault that hurts the converter, such as a misfire, burning oil, or running rich",
                "a floor mat pressing or jamming the pedal",
                "an idle relearn still needed after the battery was disconnected",
                "a faulty power steering pressure switch",
                "a weak alternator or charging fault, which makes the engine computer raise the idle",
                "less often, an engine that runs lean or hot, or an EGR fault",
                "real knock, from fuel with a lower octane than the maker calls for, carbon in the cylinders, or an engine that runs lean or hot",
            ),
            other,
        )
    }

    @Test
    fun aLeanCodeRanksTheVacuumLeakFirst() {
        assertEquals(
            listOf(
                listOf(RepairKind.VacuumLeak),
                listOf(RepairKind.MafSensor),
                listOf(RepairKind.FuelPressure),
                listOf(RepairKind.FuelInjector),
                listOf(RepairKind.ExhaustLeak),
            ),
            kindsOf("P0171"),
        )
    }

    @Test
    fun anOxygenSensorCodeNamesTheSensorAtItsPosition() {
        assertEquals(listOf(RepairKind.FrontOxygenSensor), kindsOf("P0133").first())
        assertEquals(listOf(RepairKind.RearOxygenSensor), kindsOf("P0137").first())
        assertEquals(listOf(RepairKind.RearOxygenSensor), kindsOf("P0420")[1])
    }

    @Test
    fun aSensorCircuitCodeNamesItsOwnSensor() {
        assertEquals(listOf(RepairKind.MafSensor), kindsOf("P0102")[1])
        assertEquals(listOf(RepairKind.ThrottlePositionSensor), kindsOf("P0122")[1])
    }

    @Test
    fun aCauseNamesAKindAndNeverOtherBesideAKnownOne() {
        assertFailsWith<IllegalArgumentException> { Cause("a mystery", emptyList()) }
        assertFailsWith<IllegalArgumentException> { Cause("a mystery", RepairKind.Other, RepairKind.Wiring) }
    }
}

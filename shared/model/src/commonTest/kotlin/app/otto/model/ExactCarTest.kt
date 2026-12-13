package app.otto.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ExactCarTest {
    private val accord = CarDetails("HONDA", "Accord", 2003, Engine.Combustion(3.0, 6), Fuel.Gasoline)

    @Test
    fun anEngineWithItsCodeSettlesTheExactCar() {
        assertEquals(ExactCar.Resolved, ExactCar.of(accord.copy(engine = Engine.Combustion(3.0, 6, code = "J30A4"))))
    }

    @Test
    fun anEngineWithoutItsCodeLeavesTheExactCarUnknown() {
        assertEquals(ExactCar.Unknown, ExactCar.of(accord))
    }

    @Test
    fun noEngineOrAnElectricMotorLeavesTheExactCarUnknown() {
        assertEquals(ExactCar.Unknown, ExactCar.of(CarDetails.None))
        assertEquals(ExactCar.Unknown, ExactCar.of(accord.copy(engine = Engine.ElectricMotor, fuel = Fuel.Electric)))
    }

    @Test
    fun aTrimAloneDoesNotSettleTheEngine() {
        assertEquals(ExactCar.Unknown, ExactCar.of(accord.copy(build = Build(trim = "EX-V6", transmission = Transmission(Gearbox.Automatic, 5)))))
    }

    @Test
    fun twoOrMoreCandidatesMakeAnUnsettledCarAmbiguous() {
        val candidates = listOf(Candidate(Engine.Combustion(3.0, 6, induction = Induction.Turbocharged)), Candidate(Engine.Combustion(2.5, 6)))
        assertEquals(ExactCar.Ambiguous(candidates), ExactCar.of(accord, candidates))
        assertEquals(ExactCar.Unknown, ExactCar.of(accord, candidates.take(1)))
    }

    @Test
    fun anEngineCodeSettlesTheCarWhateverTheCandidates() {
        val candidates = listOf(Candidate(Engine.Combustion(3.0, 6)), Candidate(Engine.Combustion(2.5, 6)))
        assertEquals(ExactCar.Resolved, ExactCar.of(accord.copy(engine = Engine.Combustion(3.0, 6, code = "J30A4")), candidates))
    }

    @Test
    fun anAmbiguousCarNeedsTwoCandidatesToChooseFrom() {
        assertFailsWith<IllegalArgumentException> { ExactCar.Ambiguous(listOf(Candidate(Engine.Combustion(3.0, 6)))) }
    }
}

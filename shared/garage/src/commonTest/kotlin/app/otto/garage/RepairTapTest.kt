package app.otto.garage

import app.otto.model.AnsweredBy
import app.otto.model.CarId
import app.otto.model.DriverAnswer
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class RepairTapTest {
    private val now = Instant.parse("2027-02-10T12:00:00Z")
    private val misfire = setOf(DtcCode.parse("P0302")!!)

    private fun fixed(age: Duration, answer: DriverAnswer? = null, asks: List<Instant> = emptyList(), kind: RepairKind = RepairKind.IgnitionCoil) =
        Diagnosis(now - 70.days, null, misfire, listOf(kind), DiagnosisState.Fixed(Fix(FixSource.Told(now - age), kind), answer, asks))

    private fun said(worked: RepairWorked, age: Duration) = DriverAnswer(worked, now - age, AnsweredBy.Tap)

    private fun car(vararg diagnoses: Diagnosis) = SavedCar(CarId("civic"), "Civic", null, listOf(Scan(now - 1.days, carScan(stored = codes("P0302")))), diagnoses = diagnoses.toList())

    private fun shows(diagnosis: Diagnosis): Boolean = car(diagnosis).repairToTap(now) != null

    @Test
    fun theCardShowsFromHalfADayToSixtyDaysAfterTheFix() =
        assertEquals(listOf(false, true, true, false), listOf(11.hours, 12.hours, 60.days, 61.days).map { shows(fixed(it)) })

    @Test
    fun anAnswerHidesTheCardForGoodOnAYesAndForAWeekWhenNotSure() {
        assertEquals(false, shows(fixed(30.days, said(RepairWorked.Yes, 20.days))))
        assertEquals(false, shows(fixed(30.days, said(RepairWorked.NotSure, 6.days))))
        assertEquals(true, shows(fixed(30.days, said(RepairWorked.NotSure, 7.days))))
    }

    @Test
    fun theCardStaysAWeekAfterOttosLastQuestionOutLoud() {
        assertEquals(true, shows(fixed(30.days, asks = listOf(now - 1.days))))
        assertEquals(true, shows(fixed(30.days, asks = listOf(now - 20.days))))
        assertEquals(true, shows(fixed(30.days, asks = listOf(now - 20.days, now - 6.days))))
        assertEquals(false, shows(fixed(30.days, asks = listOf(now - 20.days, now - 7.days))))
    }

    @Test
    fun onlyTheNewestFixShows() {
        val newest = fixed(3.days, kind = RepairKind.SparkPlugs)
        assertEquals(newest, car(fixed(10.days), newest, fixed(20.days)).repairToTap(now)?.diagnosis)
        assertEquals(null, car().repairToTap(now))
    }

    @Test
    fun anOpenOrJudgedCaseHasNoCard() {
        assertEquals(false, shows(fixed(3.days).copy(state = DiagnosisState.Open)))
        assertEquals(false, shows(fixed(3.days).copy(state = DiagnosisState.Failed(Fix(FixSource.Told(now - 3.days), RepairKind.IgnitionCoil), now - 1.days, misfire, FixProof.Scan))))
    }

    @Test
    fun aTapStopsTheQuestionOutLoud() {
        val garage = Garage(listOf(car(fixed(3.days))))
        val tap = garage.cars.single().repairToTap(now)!!
        assertEquals(listOf(true, false, false, false), listOf(null, RepairWorked.Yes, RepairWorked.No, RepairWorked.NotSure).map { worked ->
            val answered = worked?.let { garage.repairTapped(CarId("civic"), tap, it, now) } ?: garage
            answered.cars.single().repairToAsk(now + 1.days) != null
        })
    }

    @Test
    fun aTapIsKeptWithTheCaseAsTheDriversOwnAnswer() {
        val garage = Garage(listOf(car(fixed(3.days))))
        val tapped = garage.repairTapped(CarId("civic"), garage.cars.single().repairToTap(now)!!, RepairWorked.No, now).cars.single().diagnoses.single()
        assertEquals(DriverAnswer(RepairWorked.No, now, AnsweredBy.Tap), (tapped.state as DiagnosisState.Failed).answer)
        assertEquals(FixGrade.Bronze, tapped.grade(emptyList()))
    }

    @Test
    fun ottosTakeLeavesTheFixOnTheCardToTheCard() {
        assertEquals(OttosTake.NeedsScan, car(fixed(3.days)).ottosTake(now, openIssues = emptyList()))
        val worked = car(fixed(3.days, said(RepairWorked.Yes, 1.hours)))
        assertEquals(OttosTake.Steps(listOf(TakeStep.ConfirmFix(misfire.toList(), RepairKind.IgnitionCoil))), worked.ottosTake(now, openIssues = emptyList()))
    }

    @Test
    fun aFixForAProblemWithNoCodeHasACardToo() {
        val leak = fixed(3.days).copy(codes = emptySet(), symptom = Symptom.Leak)
        val tap = car(leak).repairToTap(now)
        assertEquals(leak, tap?.diagnosis)
        assertEquals("A leak", tap?.about)
    }
}

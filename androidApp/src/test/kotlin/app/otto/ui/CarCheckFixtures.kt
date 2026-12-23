package app.otto.ui

import app.otto.cartools.GarageCodePlaybooks
import app.otto.garage.CallLive
import app.otto.garage.CallRead
import app.otto.garage.SavedCar
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Units
import app.otto.obd.DtcCode
import app.otto.voice.Amount
import app.otto.voice.BankVerdict
import app.otto.voice.CarBulletin
import app.otto.voice.ComponentReports
import app.otto.voice.CylinderCount
import app.otto.voice.GuidedTest
import app.otto.voice.KnowledgePack
import app.otto.voice.MisfireTotal
import app.otto.voice.NamedAmount
import app.otto.voice.OwnerReports
import app.otto.voice.PlaybookFacts
import app.otto.voice.PlaybookLookup
import app.otto.voice.RecallCampaign
import app.otto.voice.TestOutcome
import app.otto.voice.TestResult
import app.otto.voice.TestResults
import app.otto.voice.TestRun
import app.otto.voice.TestStep
import kotlin.time.Instant
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate

val truck: SavedCar = car("Truck").copy(told = CarDetails("Ford", "F-150", 2017, Engine.Combustion(3.5, 6), Fuel.Gasoline))

val recallsReadAt = Instant.parse("2026-12-22T12:00:00Z")

val airbagRecall = RecallCampaign(
    campaignNumber = "21V123000",
    component = "AIR BAGS:FRONTAL:DRIVER SIDE:INFLATOR MODULE",
    summary = "The driver's air bag inflator can break apart when the air bag opens.",
    consequence = "Metal pieces can hit the people in the car.",
    remedy = "Dealers replace the inflator, free of charge.",
    reportedOn = LocalDate(2021, 3, 12),
    parkIt = true,
    parkOutside = false,
    overTheAir = false,
    filedUnder = listOf("F-150"),
)

val cameraRecall = airbagRecall.copy(
    campaignNumber = "24V500000",
    component = "BACK OVER PREVENTION: SENSING SYSTEM: CAMERA",
    summary = "The rear camera picture can stay blank in reverse.",
    consequence = "A blank picture makes a crash more likely.",
    remedy = "An update fixes the camera software.",
    reportedOn = LocalDate(2024, 7, 2),
    parkIt = false,
    overTheAir = true,
)

val truckPack = KnowledgePack(
    filedUnder = listOf("F-150"),
    readAt = recallsReadAt,
    stale = false,
    recalls = listOf(airbagRecall, cameraRecall),
    ownerReports = OwnerReports(
        total = 1_412,
        components = listOf(
            ComponentReports("ELECTRICAL SYSTEM", 140, crashes = 2, fires = 1, injuries = 0, deaths = 0, newestFiledOn = LocalDate(2026, 11, 3)),
            ComponentReports("POWER TRAIN", 1, crashes = 0, fires = 0, injuries = 0, deaths = 0, newestFiledOn = LocalDate(2026, 10, 9)),
        ),
    ),
)

fun degrees(value: Double) = Amount(value, "°C", 0)

private fun trim(value: Double) = Amount(value, "%", 1, signed = true)

val leanVerdict = TestRun.Verdict(
    listOf(
        BankVerdict(1, "the trim comes back to normal, which points to a vacuum leak", listOf(NamedAmount("trim at idle", trim(16.4)), NamedAmount("trim at 2,500 rpm", trim(5.5)))),
        BankVerdict(2, "no leak shows", listOf(NamedAmount("trim at idle", trim(1.2)), NamedAmount("trim at 2,500 rpm", trim(0.8)))),
    ),
)

private val leanSteps = listOf(TestStep.WarmUp(degrees(70.0)), TestStep.Idle(1_000, 20), TestStep.ParkedRev(2_300, 2_700, 20))

val leanFacts = PlaybookFacts(
    code = "P0171",
    meaning = "System Too Lean Bank 1",
    alsoCovers = listOf("P0174", "P2187"),
    causes = listOf("a vacuum leak", "a dirty mass air flow sensor", "a weak fuel pump or a clogged filter"),
    fix = "Find the leak with smoke or a spray test, and replace the hose or gasket that leaks.",
    costLowUsd = 150,
    costHighUsd = 1_400,
    test = GuidedTest("the vacuum leak test", leanSteps, TestRun.StepsLeft(leanSteps.drop(1))),
    bulletins = listOf(CarBulletin("the intake manifold gasket shrinks in the cold", "Bulletin 18-042-20")),
    ownerReports = listOf(CarBulletin("the hose behind the intake splits near 100,000 miles", "owner forums")),
)

fun checkedFacts(code: DtcCode, car: CarDetails, live: CallLive = CallLive.Off): PlaybookLookup =
    runBlocking { GarageCodePlaybooks({ car }, { null }, { live }, { _, _ -> CallRead.NoAdapter }, { Units.UsCustomary }, { null }).lookUp(code.value) }

fun PlaybookFacts.testing(run: TestRun) = copy(test = checkNotNull(test).copy(outcome = run))

val truckTests = TestResults.Reported(
    misfires = listOf(CylinderCount(1, 12, 3), CylinderCount(2, 0, 0), CylinderCount(3, null, null)),
    misfireTotal = MisfireTotal(1_012, 3),
    tests = listOf(
        TestResult("catalyst bank 1", "conversion efficiency", null, 0.92, lowest = 0.1, highest = 0.8, TestOutcome.Failed),
        TestResult("evaporative system", "small leak", "kPa", 0.31, lowest = null, highest = 0.35, TestOutcome.PassedCloseToLimit),
        TestResult("oxygen sensor bank 1", "switch time", "s", 0.05, lowest = 0.01, highest = null, TestOutcome.PassedWithMargin),
        TestResult("secondary air", "air flow", "g/s", 0.0, lowest = null, highest = null, TestOutcome.NotRunYet),
    ),
    notRead = listOf("the heated catalyst"),
)

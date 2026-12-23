package app.otto.garage

import app.otto.model.CarDetails
import app.otto.model.AnsweredBy
import app.otto.model.CarId
import app.otto.model.DriverAnswer
import app.otto.model.DoneWhen
import app.otto.model.EntrySource
import app.otto.model.Fuel
import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.ServiceEntry
import app.otto.model.ServiceWork
import app.otto.obd.DebugLog
import app.otto.obd.DtcCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class OutcomeUploaderTest {
    private val civic = CarId("civic")
    private val p0171 = DtcCode.parse("P0171")!!
    private val fixedOn = Instant.parse("2027-01-10T00:00:00Z")
    private val o2Sensor = ServiceEntry(ServiceWork.Described.of("Replaced the front O2 sensor")!!, DoneWhen.On(LocalDate(2027, 1, 10)), null, EntrySource.App)
    private val ranked = listOf(RepairKind.VacuumLeak, RepairKind.FrontOxygenSensor)
    private val details = CarDetails("Honda", "Civic", 2016, null, Fuel.Gasoline)
    private val file = MemoryFile()
    private val helping = MutableStateFlow(true)
    private val server = FakeOutcomeUploads()
    private var ids = 0

    private fun fixed(): Garage {
        val garage = Garage().add(civic, "Civic")
            .diagnosed(civic, fixedOn - 3.days, setOf(p0171), ranked)
            .logService(civic, o2Sensor)
            .fixed(civic, p0171, Fix(FixSource.Logged(o2Sensor), RepairKind.FrontOxygenSensor))
        return garage.copy(cars = garage.cars.map { it.copy(told = details) })
    }

    private fun Garage.scanned(daysAfterFix: Int, vararg stored: String): Garage {
        val scan = Scan(fixedOn + daysAfterFix.days, carScan(stored = codes(*stored)))
        return (receive(scan, FilingTarget.UserPicked(civic)) as Received.Saved).garage
    }

    private fun confirmed(): Garage = fixed().scanned(daysAfterFix = 16)

    private class Phone(val saved: SavedGarage, val uploader: OutcomeUploader, val running: Job)

    private suspend fun TestScope.started(garage: Garage? = null): Phone {
        val saved = SavedGarage(GarageStore(file, KeptCopies()))
        if (garage != null) saved.update { garage }
        val uploader = OutcomeUploader(saved, server, { null }, helping, DebugLog.Off, newId = { "id-${++ids}" })
        val running = backgroundScope.launch { uploader.run() }
        runCurrent()
        return Phone(saved, uploader, running)
    }

    private suspend fun TestScope.restarted(phone: Phone): Phone {
        phone.running.cancel()
        return started()
    }

    private fun sent(stage: OutcomeStage, grade: FixGrade?) = DiagnosisOutcome("id-1", details, setOf(p0171), null, ranked, stage, grade, evidence = null)

    private suspend fun TestScope.change(phone: Phone, change: (Garage) -> Garage) {
        phone.saved.update(change)
        runCurrent()
    }

    private fun Phone.copy(): OutcomeCopy = saved.garage.value!!.car(civic)!!.diagnoses.single().upload

    @Test
    fun aConfirmedFixIsSentOnceWithTheCarCodesRankingFixAndDays() = runTest {
        val phone = started(confirmed())

        assertEquals(listOf(sent(OutcomeStage.Judged(RepairKind.FrontOxygenSensor, FixResult.Confirmed, FixProof.Scan, 16), FixGrade.Silver)), server.sent)
        assertEquals(OutcomeCopy.Sent("id-1"), phone.copy())
        restarted(phone)
        assertEquals(1, server.sent.size)
    }

    @Test
    fun aFailedFixIsSentWithTheDaysUntilTheCodeCameBack() = runTest {
        started(fixed().scanned(daysAfterFix = 2).scanned(daysAfterFix = 5, "P0171"))

        assertEquals(listOf(sent(OutcomeStage.Judged(RepairKind.FrontOxygenSensor, FixResult.Failed, FixProof.Scan, 5), FixGrade.Gold)), server.sent)
    }

    @Test
    fun anOutcomeJudgedWhileTheSwitchIsOffIsNeverSent() = runTest {
        helping.value = false
        val phone = started(confirmed())

        helping.value = true
        runCurrent()

        assertEquals(emptyList(), server.sent)
        assertEquals(OutcomeCopy.Withheld, phone.copy())
    }

    @Test
    fun aFailedSendIsRetriedWithTheSameIdAndAfterARestart() = runTest {
        server.failing = true
        val phone = started(confirmed())
        advanceTimeBy(OutcomeUploader.FIRST_WAIT + 1.seconds)
        server.failing = false
        restarted(phone)

        assertEquals(listOf("id-1", "id-1", "id-1"), server.tried)
        assertEquals(listOf("id-1"), server.sent.map { it.id })
    }

    @Test
    fun aRefusedOutcomeIsNotSentAgain() = runTest {
        server.refusing = true
        val phone = started(confirmed())
        restarted(phone)

        assertEquals(listOf("id-1"), server.tried)
        assertEquals(OutcomeCopy.Withheld, phone.copy())
    }

    @Test
    fun aDueOutcomeWaitsWhileTheSwitchIsOffAndIsSentWhenItIsBackOn() = runTest {
        server.failing = true
        started(confirmed())
        helping.value = false
        server.failing = false
        advanceTimeBy(OutcomeUploader.LONGEST_WAIT)
        assertEquals(emptyList(), server.sent)

        helping.value = true
        runCurrent()

        assertEquals(listOf("id-1"), server.sent.map { it.id })
    }

    @Test
    fun withholdingUnsentOutcomesKeepsThemFromTheServer() = runTest {
        server.failing = true
        val phone = started(confirmed())

        assertEquals(true, phone.uploader.withholdUnsent())
        server.failing = false
        advanceTimeBy(OutcomeUploader.LONGEST_WAIT)

        assertEquals(emptyList(), server.sent)
        assertEquals(OutcomeCopy.Withheld, phone.copy())
    }

    @Test
    fun everyStageOfACaseIsSentUnderOneId() = runTest {
        val open = Garage().add(civic, "Civic").diagnosed(civic, fixedOn - 3.days, setOf(p0171), ranked)
        val phone = started(open.copy(cars = open.cars.map { it.copy(told = details) }))
        change(phone) { it.diagnosed(civic, fixedOn - 2.days, setOf(p0171), ranked) }
        change(phone) { it.logService(civic, o2Sensor, FixFor(p0171, RepairKind.FrontOxygenSensor)) }
        change(phone) { it.repairAnswered(civic, fixedOn - 2.days, RepairKind.FrontOxygenSensor, DriverAnswer(RepairWorked.Yes, fixedOn + 2.days, AnsweredBy.Voice)) }
        change(phone) { it.scanned(daysAfterFix = 16) }
        change(phone) { it.deleteService(civic, o2Sensor) }

        val stages = listOf(
            sent(OutcomeStage.Open, null),
            sent(OutcomeStage.Open, null),
            sent(OutcomeStage.Fixed(RepairKind.FrontOxygenSensor, driverSaysItWorked = false), null),
            sent(OutcomeStage.Fixed(RepairKind.FrontOxygenSensor, driverSaysItWorked = true), FixGrade.Bronze),
            sent(OutcomeStage.Judged(RepairKind.FrontOxygenSensor, FixResult.Confirmed, FixProof.Scan, 16), FixGrade.Silver),
            sent(OutcomeStage.Open, null),
        )
        assertEquals(stages, server.sent)
        assertEquals(OutcomeCopy.Sent("id-1"), phone.copy())
    }

    @Test
    fun aCaseNamesItsNewestCallAndTheVersionThatTookItAndACaseFromAnOlderVersionNamesNeither() = runTest {
        val phone = started(Garage().add(civic, "Civic").diagnosed(civic, fixedOn - 9.days, setOf(p0171), ranked))
        change(phone) { it.diagnosed(civic, fixedOn - 5.days, setOf(p0171), ranked, appVersion = "0.9.0") }
        change(phone) { it.diagnosed(civic, fixedOn - 3.days, setOf(p0171), ranked, appVersion = "0.9.1") }
        change(phone) { it.logService(civic, o2Sensor, FixFor(p0171, RepairKind.FrontOxygenSensor)) }

        val newest = GuessOrigin("0.9.1", fixedOn - 3.days)
        assertEquals(listOf(null, GuessOrigin("0.9.0", fixedOn - 5.days), newest, newest), server.sent.map { it.origin })
        assertEquals(OutcomeCopy.Sent("id-1"), phone.copy())
    }

    @Test
    fun askingAboutARepairSendsNothing() = runTest {
        val phone = started(fixed())
        change(phone) { it.repairAsked(civic, fixedOn - 3.days, fixedOn + 1.days) }
        change(phone) { it.repairAnswered(civic, fixedOn - 3.days, RepairKind.FrontOxygenSensor, DriverAnswer(RepairWorked.NotSure, fixedOn + 2.days, AnsweredBy.Voice)) }

        assertEquals(listOf(sent(OutcomeStage.Fixed(RepairKind.FrontOxygenSensor, driverSaysItWorked = false), null)), server.sent)
    }

    @Test
    fun aCaseThatChangesWhileTheSwitchIsOffIsNeverSentAgain() = runTest {
        val phone = started(fixed())
        helping.value = false
        runCurrent()
        change(phone) { it.scanned(daysAfterFix = 16) }
        helping.value = true
        change(phone) { it.deleteService(civic, o2Sensor) }

        assertEquals(1, server.sent.size)
        assertEquals(OutcomeCopy.Withheld, phone.copy())
    }

    @Test
    fun aCaseThatChangesWhileItIsBeingSentIsSentAgain() = runTest {
        server.answering = CompletableDeferred()
        val phone = started(fixed())
        change(phone) { it.scanned(daysAfterFix = 16) }
        server.answering?.complete(Unit)
        runCurrent()

        assertEquals(
            listOf(
                sent(OutcomeStage.Fixed(RepairKind.FrontOxygenSensor, driverSaysItWorked = false), null),
                sent(OutcomeStage.Judged(RepairKind.FrontOxygenSensor, FixResult.Confirmed, FixProof.Scan, 16), FixGrade.Silver),
            ),
            server.sent,
        )
        assertEquals(OutcomeCopy.Sent("id-1"), phone.copy())
    }

    @Test
    fun aSentCaseIsNotSentAgainAfterTheUserAskedToDeleteTheirData() = runTest {
        val phone = started(fixed())
        phone.uploader.withholdUnsent()
        change(phone) { it.scanned(daysAfterFix = 16) }

        assertEquals(1, server.sent.size)
        assertEquals(OutcomeCopy.Withheld, phone.copy())
    }

    private fun savedBefore(rest: String) =
        """{"cars":[{"id":"civic","name":"Civic","diagnoses":[{"call":1,"codes":["P0171"],"kinds":["vacuum_leak"],$rest}]}]}"""

    private val oldFix = """"fix":{"description":"New hose","source":"App","doneOn":"2027-01-10"},"fixKind":"vacuum_leak""""

    @Test
    fun aCaseSavedBeforeEveryStageWasSentStaysOnThePhoneUntilItChanges() = runTest {
        listOf(""""state":"Open"""", """"state":"Fixed",$oldFix""").forEach { rest ->
            file.text = savedBefore(rest)
            started().running.cancel()
        }
        assertEquals(emptyList(), server.sent)

        change(started()) { it.scanned(daysAfterFix = 14) }
        assertEquals(listOf(OutcomeStage.Judged(RepairKind.VacuumLeak, FixResult.Confirmed, FixProof.Scan, 14)), server.sent.map { it.stage })
    }

    @Test
    fun aResultSavedByAnOlderAppKeepsItsPlaceInTheQueue() = runTest {
        val confirmed = """"state":"Confirmed",$oldFix,"endedAt":1801000000000"""
        val copies = listOf("", ""","outcome":"Due","outcomeId":"id-7"""", ""","outcome":"Sent"""", ""","outcome":"Withheld"""").map { outcome ->
            file.text = savedBefore(confirmed + outcome)
            val load = GarageStore(file, KeptCopies()).load()
            assertEquals(emptyList(), load.problems)
            load.garage.car(civic)!!.diagnoses.single().upload
        }
        assertEquals(listOf(OutcomeCopy.Undecided(), OutcomeCopy.Due("id-7"), OutcomeCopy.Withheld, OutcomeCopy.Withheld), copies)
    }

    @Test
    fun eachOutcomeCopyComesBackAfterARestart() = runTest {
        val due = confirmed().dueAs("id-7")
        val sent = due.outcomeCopied(due.dueOutcomes().single(), OutcomeCopy.Sent("id-7"))
        val changed = sent.deleteService(civic, o2Sensor)
        listOf(confirmed(), due, sent, changed, confirmed().decideOutcomes(send = false, emptyMap()) { "unused" }).forEach { garage ->
            GarageStore(file, KeptCopies()).save(garage)
            assertEquals(LoadedGarage(garage, problems = emptyList()), GarageStore(file, KeptCopies()).load())
        }
        assertEquals(OutcomeCopy.Undecided("id-7"), changed.car(civic)!!.diagnoses.single().upload)
    }
}

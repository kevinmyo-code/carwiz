package app.otto.voice

import app.otto.model.RepairKind
import app.otto.model.RepairWorked
import app.otto.model.Symptom
import app.otto.model.UserName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.runTest

class DistillJobTest {
    private val log = mutableListOf<String>()
    private val memoryFile = FakeMemoryFile()
    private val pastCalls = FakePastCallsFile()
    private val book = MemoryBook(memoryFile, FakeUnreadableCopy(), { today }, VoiceLog { log += it })
    private val shake = talk(today - 2.hours, "My car shakes above 60 on the highway").copy(appVersion = "0.8.0")
    private val brakes = talk(today - 1.hours, "My brakes squeal in the morning")
    private var onACall = false
    private var carsInGarage = setOf(gtiId)

    private fun talk(started: kotlin.time.Instant, said: String) = aCall(started).copy(
        garageCar = PastCallCar.Own(gtiId),
        lines = listOf(PastLine.Said(TranscriptLine.Who.User, said, 1.seconds), PastLine.Said(TranscriptLine.Who.User, "Thanks", 5.seconds)),
    )

    private fun history() = CallHistory(pastCalls, FakeUnreadableCopy(), { today }, VoiceLog { log += it })

    private val names = object : NameBook {
        var held: UserName = UserName.NotAsked

        override suspend fun name(): UserName = held

        override suspend fun save(name: UserName) {
            held = name
        }
    }

    private val diagnoses = RecordingDiagnoses()
    private val lean = CallDiagnosis(listOf("P0171"), listOf(RepairKind.VacuumLeak, RepairKind.MafSensor))

    private suspend fun job(distiller: CallDistiller, onPhone: List<PastCall> = listOf(shake, brakes)): DistillJob {
        history().apply { onPhone.forEach { keep(it) } }
        book.load()
        book.track(shake)
        book.track(brakes)
        return DistillJob(book, history(), distiller, { it in carsInGarage }, { onACall }, VoiceLog { log += it }, diagnoses, names)
    }

    @Test
    fun aNameTheDistilHeardIsSavedAndADistilWithNoNameLeavesItAlone() = runTest {
        job(FakeCallDistiller(Distilled.Changes("Gave their name", emptyList(), UserName.Known("Sam")), Distilled.Changes("Asked about brakes", emptyList()))).run()
        assertEquals(UserName.Known("Sam"), names.held)
        assertTrue("user name saved from distil: known" in log, log.toString())
    }

    @Test
    fun aDeclineTheDistilHeardIsSaved() = runTest {
        job(FakeCallDistiller(Distilled.Changes("Would rather not say", emptyList(), UserName.Declined), Distilled.Changes("Asked about brakes", emptyList()))).run()
        assertEquals(UserName.Declined, names.held)
    }

    private suspend fun ledger() = book.kept()!!.ledger

    @Test
    fun aDiagnosisTheDistilHeardIsSavedOnceOnTheCallsCarWithTheVersionThatTookTheCall() = runTest {
        job(FakeCallDistiller(Distilled.Changes("Asked about P0171", emptyList(), diagnosis = lean), Distilled.Changes("Asked about brakes", emptyList()))).run()
        assertEquals(listOf(SavedDiagnosis(gtiId, shake.started, lean, "0.8.0")), diagnoses.saved)
    }

    @Test
    fun aCallWithNoCarInTheGarageSavesNoDiagnosis() = runTest {
        val noCar = shake.copy(garageCar = PastCallCar.NoCar)
        job(FakeCallDistiller(Distilled.Changes("Asked about P0171", emptyList(), diagnosis = lean), Distilled.Changes("Asked about brakes", emptyList())), onPhone = listOf(noCar, brakes)).run()
        assertEquals(DistillState.Done, ledger()[shake.started])
        assertEquals(emptyList(), diagnoses.saved)
    }

    @Test
    fun aDiagnosisThatFailsToSaveIsLoggedAndTheMemoryIsStillKept() = runTest {
        diagnoses.saveFails = true
        val distiller = FakeCallDistiller(
            Distilled.Changes("Asked about P0171", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Check engine light with P0171")), diagnosis = lean),
            Distilled.Changes("Asked about brakes", emptyList()),
        )
        job(distiller).run()
        assertEquals(listOf(DistillState.Done, DistillState.Done), listOf(ledger()[shake.started], ledger()[brakes.started]))
        assertEquals(listOf("Check engine light with P0171"), (book.recall() as Recall.Known).cars.getValue(gtiId).issues.map { it.text })
        assertTrue(log.any { "diagnosis not saved from distil call=${shake.started.toEpochMilliseconds()}" in it }, log.toString())
    }

    private val coil = CallDiagnosis(listOf("P0302"), listOf(RepairKind.IgnitionCoil, RepairKind.SparkPlugs))
    private val coilReplaced = RepairCase(today - 30.days, coil, RepairKind.IgnitionCoil, toAsk = true)
    private val openLeak = RepairCase(today - 20.days, CallDiagnosis(emptyList(), listOf(RepairKind.OilPanGasket), Symptom.Leak))
    private val brakesOnly = Distilled.Changes("Asked about brakes", emptyList())

    private fun PastCall.openedWith(ottoSaid: String) = copy(lines = listOf<PastLine>(PastLine.Said(TranscriptLine.Who.Otto, ottoSaid, 0.seconds)) + lines)

    @Test
    fun theDistillerSeesTheCarsCasesAndEachAnswerIsSavedOnItsCase() = runTest {
        diagnoses.cases = listOf(coilReplaced, openLeak)
        val answers = listOf(RepairAnswer(coilReplaced, RepairKind.IgnitionCoil, RepairWorked.No), RepairAnswer(openLeak, RepairKind.OilPanGasket, RepairWorked.Yes))
        val distiller = FakeCallDistiller(Distilled.Changes("Two repairs", emptyList(), repairs = answers), brakesOnly)
        job(distiller).run()
        assertEquals(listOf(coilReplaced, openLeak), distiller.listed.first())
        assertEquals(answers.map { shake.started to it }, diagnoses.answers)
    }

    @Test
    fun aDiagnosisOfTheProblemTheUserSaidIsFixedIsDroppedAndAnyOtherIsKept() = runTest {
        diagnoses.cases = listOf(coilReplaced)
        val sameCode = CallDiagnosis(listOf("P0302"), listOf(RepairKind.FuelInjector))
        fun coilWorked(diagnosis: CallDiagnosis) =
            Distilled.Changes("Coil", emptyList(), diagnosis = diagnosis, repairs = listOf(RepairAnswer(coilReplaced, RepairKind.IgnitionCoil, RepairWorked.Yes)))
        job(FakeCallDistiller(coilWorked(sameCode), coilWorked(lean))).run()
        assertEquals(listOf(lean), diagnoses.saved.map { it.diagnosis })
    }

    @Test
    fun aDiagnosisOfTheProblemTheUserSaidIsNotFixedIsKept() = runTest {
        diagnoses.cases = listOf(coilReplaced)
        val next = CallDiagnosis(listOf("P0302"), listOf(RepairKind.FuelInjector))
        val answer = RepairAnswer(coilReplaced, RepairKind.IgnitionCoil, RepairWorked.No)
        job(FakeCallDistiller(Distilled.Changes("Coil", emptyList(), diagnosis = next, repairs = listOf(answer)), brakesOnly)).run()
        assertEquals(listOf(next), diagnoses.saved.map { it.diagnosis })
    }

    @Test
    fun theRepairOttoAskedAboutIsRecordedEvenWhenTheDistilHasToWait() = runTest {
        diagnoses.cases = listOf(coilReplaced)
        val asked = shake.openedWith("Sam, did the ignition coil fix it?")
        job(FakeCallDistiller(Distilled.Retry("daily cap")), onPhone = listOf(asked, brakes)).run()
        assertEquals(listOf(shake.started to coilReplaced), diagnoses.asked)
    }

    @Test
    fun aRepairThatWasNotTheOneToAskAboutIsNotRecordedAsAsked() = runTest {
        diagnoses.cases = listOf(coilReplaced.copy(toAsk = false), openLeak)
        job(FakeCallDistiller(brakesOnly, brakesOnly), onPhone = listOf(shake.openedWith("Did the ignition coil fix it?"), brakes)).run()
        assertEquals(emptyList(), diagnoses.asked)
    }

    @Test
    fun aQuestionTheUserCutOffIsNotRecordedAsAsked() = runTest {
        diagnoses.cases = listOf(coilReplaced)
        job(FakeCallDistiller(brakesOnly, brakesOnly), onPhone = listOf(shake, brakes.openedWith("Did the igni"))).run()
        assertEquals(emptyList(), diagnoses.asked)
    }

    @Test
    fun eachPendingCallIsDistilledOldestFirstAndTheIssueIsKept() = runTest {
        val distiller = FakeCallDistiller(
            Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph on the highway"))),
            Distilled.Changes("Asked about brakes", emptyList()),
        )
        job(distiller).run()
        assertEquals(listOf(shake, brakes), distiller.asked.map { it.first })
        assertEquals(listOf(DistillState.Done, DistillState.Done), listOf(ledger()[shake.started], ledger()[brakes.started]))
        val known = (book.recall() as Recall.Known).cars.getValue(gtiId).issues.map { it.text }
        assertEquals(listOf("Shakes above 60 mph on the highway"), known)
    }

    @Test
    fun aCallWhoseCarWasDeletedWhileItsDistilRanKeepsNothingAndIsLogged() = runTest {
        val answers = FakeCallDistiller(
            Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Drives the highway to work"))),
            Distilled.Changes("Asked about brakes", emptyList()),
        )
        val job = job(CallDistiller { call, known, profile, cases -> answers.distill(call, known, profile, cases).also { carsInGarage = emptySet() } })
        job.run()
        assertEquals(listOf(shake), answers.asked.map { it.first })
        assertEquals(MemoryStore.Empty.copy(ledger = ledger()), book.kept())
        assertEquals(DistillState.Skipped(MemoryStore.CAR_DELETED), ledger()[shake.started])
        assertTrue(log.any { "its car was deleted" in it }, log.toString())
    }

    @Test
    fun aCallWhoseCarIsAlreadyDeletedIsNeverSentToTheModel() = runTest {
        val distiller = FakeCallDistiller()
        val job = job(distiller)
        carsInGarage = emptySet()
        job.run()
        assertEquals(emptyList(), distiller.asked)
        assertEquals(DistillState.Skipped(MemoryStore.CAR_DELETED), ledger()[shake.started])
        assertEquals(DistillState.Skipped(MemoryStore.CAR_DELETED), ledger()[brakes.started])
    }

    @Test
    fun theSecondCallIsToldWhatTheFirstOneLearned() = runTest {
        val distiller = FakeCallDistiller(Distilled.Changes("Note", listOf(MemoryChange.Learn(MemoryKind.AboutUser, "Drives at night"))), Distilled.Changes("Note", emptyList()))
        job(distiller).run()
        assertEquals(listOf("Drives at night"), distiller.asked[1].second.map { it.text })
    }

    @Test
    fun theSecondCallIsToldTheProfileTheFirstOneSet() = runTest {
        val distiller = FakeCallDistiller(Distilled.Changes("Note", emptyList(), profile = listOf(ProfileChoice.HandTools)), Distilled.Changes("Note", emptyList()))
        job(distiller).run()
        assertEquals(listOf(emptyList(), listOf(ProfileChoice.HandTools)), distiller.profiles)
    }

    @Test
    fun aRefusedNoteIsLeftOutAndLogged() = runTest {
        val distiller = FakeCallDistiller(Distilled.Changes("Gave their VIN WVWZZZ1KZ6W612345", emptyList()), Distilled.Changes("Asked about brakes", emptyList()))
        job(distiller).run()
        assertEquals(listOf("Asked about brakes"), book.kept()!!.notes.map { it.text })
        assertTrue(log.any { "refused=the note: a VIN" in it }, log.toString())
    }

    @Test
    fun aRetryLeavesTheCallPendingWithNoAttemptAndStopsTheRun() = runTest {
        val distiller = FakeCallDistiller(Distilled.Retry("daily cap"))
        job(distiller).run()
        assertEquals(1, distiller.asked.size)
        assertEquals(DistillState.Pending(0), ledger()[shake.started])
    }

    @Test
    fun aFailureUsesOneAttemptAndTheThirdGivesUpButStaysUnread() = runTest {
        val distiller = FakeCallDistiller(*Array(6) { Distilled.Failed("timeout") })
        val job = job(distiller)
        repeat(3) { job.run() }
        assertEquals(DistillState.GaveUp("timeout"), ledger()[shake.started])
        assertEquals(listOf(brakes.started, shake.started), (book.recall() as Recall.Known).unread)
        assertEquals(6, distiller.asked.size)
    }

    @Test
    fun aDistillerThatThrowsCountsAsAFailure() = runTest {
        job(distiller = { _, _, _, _ -> error("boom") }).run()
        assertEquals(DistillState.Pending(1), ledger()[shake.started])
    }

    @Test
    fun aDeletedCallIsSkippedAndNeverSent() = runTest {
        val distiller = FakeCallDistiller(Distilled.Changes("Note", emptyList()))
        job(distiller, onPhone = listOf(brakes)).run()
        assertEquals(listOf(brakes), distiller.asked.map { it.first })
        assertEquals(DistillState.Skipped("the call was deleted"), ledger()[shake.started])
    }

    @Test
    fun nothingRunsDuringACall() = runTest {
        onACall = true
        val distiller = FakeCallDistiller()
        job(distiller).run()
        assertEquals(emptyList(), distiller.asked)
    }

    @Test
    fun unreadablePastCallsWaitWithoutSpendingAnAttempt() = runTest {
        val distiller = FakeCallDistiller()
        val job = job(distiller)
        pastCalls.readFails = true
        job.run()
        assertEquals(DistillState.Pending(0), ledger()[shake.started])
    }

    @Test
    fun aJobStartedBeforeTheAppLoadedItsFilesLoadsThemItself() = runTest {
        job(FakeCallDistiller())
        val distiller = FakeCallDistiller(Distilled.Changes("Asked about a shake", emptyList()), Distilled.Changes("Asked about brakes", emptyList()))
        DistillJob(MemoryBook(memoryFile, FakeUnreadableCopy(), { today }, VoiceLog { log += it }), history(), distiller, { true }, { onACall }, VoiceLog { log += it }, diagnoses).run()
        assertEquals(listOf(shake, brakes), distiller.asked.map { it.first })
    }

    @Test
    fun aCallPastTheDailyDistilCapIsSkippedQuietlyAndLoggedAndTheNextCallIsStillTried() = runTest {
        val distiller = FakeCallDistiller(Distilled.Skipped("the daily distil cap is reached"), Distilled.Skipped("the daily distil cap is reached"))
        job(distiller).run()
        assertEquals(listOf(shake, brakes), distiller.asked.map { it.first })
        assertEquals(DistillState.Skipped("the daily distil cap is reached"), ledger()[shake.started])
        assertEquals(emptyList(), (book.recall() as Recall.Known).unread)
        assertTrue(log.any { "distil skipped call=${shake.started.toEpochMilliseconds()} reason=the daily distil cap is reached" in it }, log.toString())
    }

    @Test
    fun aCallSkippedAtTheCapIsNeverSentAgain() = runTest {
        val distiller = FakeCallDistiller(Distilled.Skipped("the daily distil cap is reached"), Distilled.Changes("Asked about brakes", emptyList()))
        val job = job(distiller)
        job.run()
        job.run()
        assertEquals(listOf(shake, brakes), distiller.asked.map { it.first })
    }

    @Test
    fun aCallDeletedWhileItsDistilRanIsDroppedAndNotLoggedAsKept() = runTest {
        val distiller = CallDistiller { call, _, _, _ ->
            book.skipped(call.started, MemoryStore.CALL_DELETED)
            Distilled.Changes("Asked about a shake", listOf(MemoryChange.Learn(MemoryKind.OpenIssue, "Shakes above 60 mph on the highway")))
        }
        job(distiller).run()
        assertEquals(DistillState.Skipped(MemoryStore.CALL_DELETED), ledger()[shake.started])
        assertEquals(emptyList(), book.kept()!!.memories)
        assertTrue(log.any { "distil dropped call=${shake.started.toEpochMilliseconds()}" in it }, log.toString())
        assertTrue(log.none { "distil done" in it }, log.toString())
    }
}

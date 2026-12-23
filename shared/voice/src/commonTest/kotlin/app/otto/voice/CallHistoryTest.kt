package app.otto.voice

import app.otto.model.Fuel
import app.otto.voice.TranscriptLine.Who
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

class CallHistoryTest {
    private val file = FakePastCallsFile()
    private val copy = FakeUnreadableCopy()
    private val log = mutableListOf<String>()

    private fun history(now: Instant = today) = CallHistory(file, copy, { now }, VoiceLog { log += it })

    @Test
    fun aPhoneWithNoHistoryFileHasNoCallsYet() = runTest {
        val history = history()
        history.load()
        assertEquals(PastCalls.Kept(emptyList()), history.calls.value)
    }

    @Test
    fun aKeptCallIsStillThereAfterTheAppStartsAgain() = runTest {
        val call = aCall(today - 1.hours)
        assertEquals(CallSave.Saved, history().keep(call))
        val restarted = history()
        restarted.load()
        assertEquals(PastCalls.Kept(listOf(call)), restarted.calls.value)
    }

    @Test
    fun aKeptCallKeepsItsCarId() = runTest {
        val call = aCall(today - 1.hours).copy(garageCar = PastCallCar.Own(gtiId))
        history().keep(call)
        val restarted = history()
        restarted.load()
        assertEquals(PastCalls.Kept(listOf(call)), restarted.calls.value)
    }

    @Test
    fun aKeptGuestOrChangedCallKeepsItsKind() = runTest {
        val guest = aCall(today - 2.hours).copy(garageCar = PastCallCar.Guest)
        val changed = aCall(today - 1.hours).copy(garageCar = PastCallCar.Changed)
        history().apply {
            keep(guest)
            keep(changed)
        }
        val restarted = history()
        restarted.load()
        assertEquals(PastCalls.Kept(listOf(changed, guest)), restarted.calls.value)
    }

    @Test
    fun theNewestCallComesFirst() = runTest {
        val history = history()
        val older = aCall(today - 2.days, question = "Is it safe to drive?")
        val newer = aCall(today - 1.hours)
        history.keep(newer)
        history.keep(older)
        assertEquals(PastCalls.Kept(listOf(newer, older)), history.calls.value)
    }

    @Test
    fun aTranscriptOlderThanAYearIsDeletedFromTheFileOnLoad() = runTest {
        val old = aCall(today - 366.days)
        val recent = aCall(today - 364.days)
        history(now = today - 300.days).apply {
            keep(old)
            keep(recent)
        }
        val history = history()
        history.load()
        assertEquals(PastCalls.Kept(listOf(recent)), history.calls.value)
        val reread = history()
        reread.load()
        assertEquals(PastCalls.Kept(listOf(recent)), reread.calls.value)
        assertFalse(old.started.toEpochMilliseconds().toString() in file.text.orEmpty())
    }

    @Test
    fun anUnreadableFileIsAnErrorAndNotAnEmptyHistory() = runTest {
        file.text = "{ not json"
        val history = history()
        history.load()
        assertEquals(PastCalls.Unreadable, history.calls.value)
        assertEquals("{ not json", file.text)
    }

    @Test
    fun aFailedDiskReadIsAnErrorAndWritesNothing() = runTest {
        file.text = "kept"
        file.readFails = true
        val history = history()
        history.load()
        assertEquals(PastCalls.Unreadable, history.calls.value)
        assertEquals(CallSave.NotSaved, history.keep(aCall(today)))
        assertEquals("kept", file.text)
        assertEquals(0, file.writes)
    }

    @Test
    fun theFirstCallAfterAnUnreadableFileSetsTheOldFileAsideAndStartsANewHistory() = runTest {
        file.text = "{ not json"
        val history = history()
        history.load()
        val call = aCall(today)
        assertEquals(CallSave.Saved, history.keep(call))
        assertEquals(PastCalls.Kept(listOf(call)), history.calls.value)
        assertFalse("not json" in file.text.orEmpty())
        assertEquals("{ not json", copy.text)
    }

    @Test
    fun onlyTheLatestUnreadableFileIsSetAside() = runTest {
        file.text = "{ first"
        history().keep(aCall(today - 1.hours))
        file.text = "{ second"
        history().keep(aCall(today))
        assertEquals("{ second", copy.text)
    }

    @Test
    fun anUnreadableFileThatCannotBeSetAsideIsNotOverwritten() = runTest {
        file.text = "{ not json"
        copy.fails = true
        val history = history()
        history.load()
        assertEquals(CallSave.NotSaved, history.keep(aCall(today)))
        assertEquals("{ not json", file.text)
    }

    @Test
    fun aCopySetAside30DaysAgoIsDeletedOnLoad() = runTest {
        copy.text = "{ old"
        copy.keptAt = today - UNREADABLE_COPY_KEPT_FOR
        history().load()
        assertNull(copy.text)
    }

    @Test
    fun aCopySetAsideLessThan30DaysAgoStaysOnLoad() = runTest {
        copy.text = "{ recent"
        copy.keptAt = today - UNREADABLE_COPY_KEPT_FOR + 1.hours
        history().load()
        assertEquals("{ recent", copy.text)
    }

    @Test
    fun aCallThatCannotBeWrittenIsReportedAsNotSaved() = runTest {
        file.writeFails = true
        val history = history()
        history.load()
        assertEquals(CallSave.NotSaved, history.keep(aCall(today)))
        assertEquals(PastCalls.Kept(emptyList()), history.calls.value)
    }

    @Test
    fun eachSaveIsAnnouncedSoTheAppCanSaySo() = runTest {
        val history = history()
        val heard = mutableListOf<CallSave>()
        val listening = launch { history.saves.collect { heard += it } }
        yield()
        history.keep(aCall(today))
        yield()
        file.writeFails = true
        history.keep(aCall(today - 1.hours))
        yield()
        listening.cancel()
        assertEquals(listOf(CallSave.Saved, CallSave.NotSaved), heard)
    }

    @Test
    fun deletingACallRemovesItFromThePhone() = runTest {
        val kept = aCall(today - 2.days, question = "Is it safe to drive?")
        val deleted = aCall(today - 1.hours)
        history().apply {
            keep(kept)
            keep(deleted)
        }
        val history = history()
        history.load()
        assertTrue(history.delete(deleted.started))
        assertEquals(PastCalls.Kept(listOf(kept)), history.calls.value)
        assertFalse("Any codes?" in file.text.orEmpty())
    }

    @Test
    fun deletingAllCallsLeavesNoTranscriptOnThePhone() = runTest {
        val history = history()
        history.keep(aCall(today - 2.days))
        history.keep(aCall(today - 1.hours))
        assertTrue(history.deleteAll())
        assertEquals(PastCalls.Kept(emptyList()), history.calls.value)
        val reread = history()
        reread.load()
        assertEquals(PastCalls.Kept(emptyList()), reread.calls.value)
        assertFalse("Any codes?" in file.text.orEmpty())
    }

    @Test
    fun deletingAllCallsClearsAnUnreadableHistoryAndOwesTheServerADeleteOfEveryCall() = runTest {
        file.text = "{ not json"
        val history = history()
        history.load()
        assertTrue(history.deleteAll())
        assertEquals(PastCalls.Kept(emptyList(), listOf(ServerDelete.EveryCall)), history.calls.value)
        assertFalse("not json" in file.text.orEmpty())
        assertNull(copy.text)
    }

    @Test
    fun deletingAllCallsDeletesTheSetAsideCopy() = runTest {
        copy.text = "{ not json"
        copy.keptAt = today - 1.hours
        val history = history()
        history.keep(aCall(today))
        assertTrue(history.deleteAll())
        assertNull(copy.text)
    }

    @Test
    fun aSetAsideCopyThatCannotBeDeletedFailsDeleteAll() = runTest {
        val call = aCall(today)
        val history = history()
        history.keep(call)
        copy.text = "{ not json"
        copy.fails = true
        assertFalse(history.deleteAll())
        assertEquals(PastCalls.Kept(listOf(call)), history.calls.value)
    }

    @Test
    fun aDeleteThatCannotBeWrittenKeepsTheCallAndSaysSo() = runTest {
        val call = aCall(today)
        val history = history()
        history.keep(call)
        file.writeFails = true
        assertFalse(history.delete(call.started))
        assertFalse(history.deleteAll())
        assertEquals(PastCalls.Kept(listOf(call)), history.calls.value)
    }

    @Test
    fun eachLineKeepsItsSpeakerItsWordsAndItsCallTime() = runTest {
        history().keep(aCall(today))
        val reread = history()
        reread.load()
        val lines = (reread.calls.value as PastCalls.Kept).calls.single().lines
        assertEquals(
            listOf(
                PastLine.Said(Who.Otto, "Otto here.", 0.seconds),
                PastLine.Said(Who.User, "Any codes?", 3.seconds),
                PastLine.PhotoSent(9.seconds),
                PastLine.Said(Who.Otto, "You have one code, P0420.", 12.seconds),
            ),
            lines,
        )
    }

    @Test
    fun theGistIsWhatTheUserAskedFirst() {
        assertEquals("Any codes?", aCall(today).gist)
    }

    @Test
    fun aCallWhereTheUserSaidNothingTakesOttosLastWordsAsItsGist() {
        val call = aCall(today).let { it.copy(lines = it.lines.filterNot { line -> line is PastLine.Said && line.who == Who.User }) }
        assertEquals("You have one code, P0420.", call.gist)
    }

    @Test
    fun aCallWithNoWordsHasNoGist() {
        assertNull(aCall(today).copy(lines = listOf(PastLine.PhotoSent(1.seconds))).gist)
    }

    @Test
    fun aCallKeepsItsToolsItsVersionAndItsTrainingCopyAfterTheAppStartsAgain() = runTest {
        val call = aCall(today - 1.hours).copy(tools = listOf("read_codes"), training = TrainingCopy.Due, appVersion = "0.8.0")
        val history = history()
        history.keep(call)
        assertTrue(history.mark(call.started, TrainingCopy.Sent))
        val restarted = history()
        restarted.load()
        assertEquals(PastCalls.Kept(listOf(call.copy(training = TrainingCopy.Sent))), restarted.calls.value)
    }

    @Test
    fun aDueCallKeepsItsLogCarAndToolAnswersUntilItIsSentAndThenDropsThem() = runTest {
        val logged = listOf(LoggedLine(1.seconds, "end_of_turn reason=smart_turn after_last_word_ms=320"))
        val car = CallStartCar(2019, "Volkswagen", "GTI", 2.0, Fuel.Gasoline, listOf("P0420"))
        val answers = listOf(AnsweredTool(2.seconds, "read_freeze_frame", "rpm 2100"))
        val call = aCall(today - 1.hours).copy(training = TrainingCopy.Due, log = logged, startCar = car, toolAnswers = answers)
        val history = history()
        history.keep(call)
        val restarted = history()
        restarted.load()
        assertEquals(PastCalls.Kept(listOf(call)), restarted.calls.value)
        assertTrue(restarted.mark(call.started, TrainingCopy.Sent))
        assertEquals(PastCalls.Kept(listOf(call.copy(training = TrainingCopy.Sent, log = emptyList(), startCar = null, toolAnswers = emptyList()))), restarted.calls.value)
    }

    @Test
    fun aCallSavedBeforeUploadsExistedIsWithheldFromTraining() = runTest {
        file.text = """{"calls":[{"startedMs":${(today - 1.hours).toEpochMilliseconds()},"lengthMs":1000,"lines":[]}]}"""
        val history = history()
        history.load()
        assertEquals(TrainingCopy.Withheld, (history.calls.value as PastCalls.Kept).calls.single().training)
    }

    @Test
    fun deletingUploadedTranscriptsLeavesNoCallDueOrSentAndOwesTheServerOneDeleteOfEveryCall() = runTest {
        val history = history()
        history.keep(aCall(today - 1.hours).copy(training = TrainingCopy.Due))
        history.keep(aCall(today - 2.hours).copy(training = TrainingCopy.Sent))
        history.keep(aCall(today - 3.hours).copy(training = TrainingCopy.Refused))
        assertTrue(history.deleteUploaded())
        val kept = history.calls.value as PastCalls.Kept
        assertEquals(listOf(TrainingCopy.Withheld, TrainingCopy.Withheld, TrainingCopy.Refused), kept.calls.map { it.training })
        assertEquals(listOf(ServerDelete.EveryCall), kept.serverDeletes)
    }

    @Test
    fun withholdingDueCallsLeavesSentCallsSent() = runTest {
        val history = history()
        history.keep(aCall(today - 1.hours).copy(training = TrainingCopy.Due))
        history.keep(aCall(today - 2.hours).copy(training = TrainingCopy.Sent))
        assertTrue(history.withholdDue())
        val kept = (history.calls.value as PastCalls.Kept).calls.map { it.training }
        assertEquals(listOf(TrainingCopy.Withheld, TrainingCopy.Sent), kept)
    }
}

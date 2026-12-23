package app.otto.graph

import app.otto.garage.DiagnosisOutcome
import app.otto.garage.GuessOrigin
import app.otto.garage.OutcomeSent
import app.otto.garage.OutcomeStage
import app.otto.garage.OutcomeUploads
import app.otto.model.CarDetails
import app.otto.model.RepairKind
import app.otto.model.Symptom
import app.otto.voice.CallHistory
import app.otto.voice.PastCall
import app.otto.voice.PastCallsFile
import app.otto.voice.TrainingCopy
import app.otto.voice.VoiceLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

class CasesNameSharedCallsTest {
    private val file = Calls()

    private fun historyOf(file: PastCallsFile) = CallHistory(file, Unreadable(), { now }, VoiceLog {})

    private suspend fun sentFor(origin: GuessOrigin?, file: PastCallsFile = this.file): GuessOrigin? {
        val sent = mutableListOf<DiagnosisOutcome>()
        val cases = CasesNameSharedCalls(OutcomeUploads { outcome -> OutcomeSent.Stored.also { sent += outcome } }, historyOf(file))
        cases.upload(DiagnosisOutcome("id-1", CarDetails.None, emptySet(), Symptom.Leak, listOf(RepairKind.VacuumLeak), OutcomeStage.Open, grade = null, origin = origin))
        return sent.single().origin
    }

    @Test
    fun aCaseNamesItsCallOnlyWhileTheTextOfThatCallIsSharedOrDue() = runTest {
        val calls = TrainingCopy.entries.associateWith { copy -> now - (copy.ordinal + 1).hours }
        calls.forEach { (copy, started) -> historyOf(file).keep(PastCall(started, car = null, length = 1.minutes, lines = emptyList(), training = copy)) }
        val named = calls.filterValues { sentFor(GuessOrigin("0.9.0", it)) == GuessOrigin("0.9.0", it) }.keys
        assertEquals(setOf(TrainingCopy.Due, TrainingCopy.Sent), named)
        assertEquals(GuessOrigin("0.9.0", call = null), sentFor(GuessOrigin("0.9.0", calls.getValue(TrainingCopy.Withheld))))
    }

    @Test
    fun aCaseDoesNotNameACallThatThePhoneNoLongerHasOrCannotRead() = runTest {
        val unreadable = object : PastCallsFile {
            override suspend fun read(): String = "not json"

            override suspend fun write(text: String) = Unit
        }
        listOf(file, unreadable).forEach { assertEquals(GuessOrigin("0.9.0", call = null), sentFor(GuessOrigin("0.9.0", now), it)) }
    }

    @Test
    fun aCaseFromAnOlderVersionStaysWithoutAnOrigin() = runTest {
        assertEquals(null, sentFor(origin = null))
    }
}

package app.otto.graph

import app.otto.garage.DiagnosisOutcome
import app.otto.garage.GuessOrigin
import app.otto.garage.OutcomeSent
import app.otto.garage.OutcomeUploads
import app.otto.model.CarId
import app.otto.model.RepairKind
import app.otto.voice.CallDiagnosis
import app.otto.voice.CallDistiller
import app.otto.voice.Distilled
import app.otto.voice.PastCalls
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class CaseNamesItsCallTest {
    private val sent = mutableListOf<DiagnosisOutcome>()
    private val takingNotes = CompletableDeferred<Unit>()
    private val lean = Distilled.Changes("It runs lean.", emptyList(), diagnosis = CallDiagnosis(listOf("P0171"), listOf(RepairKind.VacuumLeak)))

    private suspend fun TestScope.afterACall(helpImprove: Boolean): CallPhone {
        val memory = MemoryFiles(Memory(), Unreadable(), CallDistiller { _, _, _, _ -> lean.also { takingNotes.await() } })
        val phone = CallPhone(this, FakeCar(vin = null), memory = memory, outcomes = OutcomeUploads { outcome -> OutcomeSent.Stored.also { sent += outcome } })
        phone.helpImprove.value = helpImprove
        phone.graph.garage.load()
        phone.graph.garage.update { it.add(CarId("gti"), "GTI") }
        phone.graph.start()
        phone.call()
        phone.ask("Why does the engine idle so rough when it is cold?")
        phone.hangUp()
        return phone
    }

    @Test
    fun aCaseNamesTheCallItCameFromAndTheVersionOfOttoThatTookIt() = runTest {
        val phone = afterACall(helpImprove = true)
        takingNotes.complete(Unit)
        phone.wait(1.seconds)
        val call = assertIs<PastCalls.Kept>(phone.graph.callHistory.calls.value).calls.single()
        assertEquals(listOf(GuessOrigin(OTTO_VERSION, call.started)), sent.map { it.origin })
    }

    @Test
    fun aCaseFromACallWhoseTextStaysOnThePhoneNamesOnlyTheVersion() = runTest {
        val phone = afterACall(helpImprove = false)
        phone.helpImprove.value = true
        takingNotes.complete(Unit)
        phone.wait(1.seconds)
        assertEquals(listOf(GuessOrigin(OTTO_VERSION, call = null)), sent.map { it.origin })
    }
}

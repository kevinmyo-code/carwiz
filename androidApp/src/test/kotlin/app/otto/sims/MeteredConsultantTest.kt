package app.otto.sims

import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.ConsultWhy
import app.otto.voice.Consultant
import java.net.SocketTimeoutException
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.runTest

class MeteredConsultantTest {
    private val request = ConsultRequest(ConsultWhy.UserAsked, "Is it the coil?", "2014 Example Hatch", listOf("P0302"), "Codes: P0302.")
    private val meter = SpendMeter(NanoUsd.ofUsd(1.0))

    private suspend fun spentOn(reply: ConsultReply): NanoUsd {
        val before = meter.spent
        assertEquals(reply, MeteredConsultant({ reply }, TalkBudget(meter)).consult(request))
        return meter.spent - before
    }

    @Test
    fun aNewAnswerIsChargedAndAReusedOneIsFree() = runTest {
        assertEquals(NanoUsd.ofUsd(0.17), spentOn(ConsultReply.Answered("The coil.", reused = false)))
        assertEquals(NanoUsd.NONE, spentOn(ConsultReply.Answered("The coil.", reused = true)))
    }

    @Test
    fun aLookThatTheBackendNeverStartedIsFree() = runTest {
        assertEquals(NanoUsd.NONE, spentOn(ConsultReply.DailyCapReached))
        assertEquals(NanoUsd.NONE, spentOn(ConsultReply.StillRunning))
    }

    @Test
    fun aLookThatMayHaveBeenBilledIsChargedAllThatWasHeld() = runTest {
        assertEquals(NanoUsd.ofUsd(0.20), spentOn(ConsultReply.Failed("the backend answered 502")))
        val lost = Consultant { throw SocketTimeoutException("timeout") }
        assertFailsWith<SocketTimeoutException> { MeteredConsultant(lost, TalkBudget(meter)).consult(request) }
        assertEquals(NanoUsd.ofUsd(0.40), meter.spent)
    }

    @Test
    fun aLookThatDoesNotFitUnderTheCapIsNeverAskedFor() = runTest {
        val budget = TalkBudget(SpendMeter(NanoUsd.ofUsd(0.199)))
        val refused = assertIs<ConsultReply.Failed>(MeteredConsultant({ error("the look was asked for") }, budget).consult(request))
        assertContains(refused.reason, "cap is spent")
        assertNotNull(budget.refusal)
    }
}

package app.otto.anthropic

import app.otto.anthropic.ReplyEvents.START
import app.otto.anthropic.ReplyEvents.STOP
import app.otto.anthropic.ReplyEvents.callStarted
import app.otto.anthropic.ReplyEvents.ending
import app.otto.anthropic.ReplyEvents.error
import app.otto.anthropic.ReplyEvents.oneRead
import app.otto.anthropic.ReplyEvents.words
import app.otto.voice.DailyLimitReached
import app.otto.voice.ModelAway
import app.otto.voice.ModelAway.Until
import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelLinkRefused
import app.otto.voice.ModelMessage
import app.otto.voice.UsageLimit
import app.otto.voice.VoiceLog
import app.otto.voicetest.FakeModelLink
import app.otto.voicetest.asked
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class AnthropicAwayTest {
    private class ConnectionLost : Exception("reset by peer")

    private val question = asked(listOf(ModelMessage.UserSaid("Hi")))
    private val heard = mutableListOf<ModelEvent>()

    private fun model(link: FakeModelLink, tokens: AnthropicTokens = AnthropicTokens { "token" }) = AnthropicLanguageModel(link, tokens, TestTimeSource(), VoiceLog {})

    private fun failing(failure: Exception) = FakeModelLink(emptyList()).also { it.failure = failure }

    private suspend fun hear(link: FakeModelLink) = model(link).stream(question).collect { heard += it }

    private suspend fun away(link: FakeModelLink): Pair<String, Until> = assertFailsWith<ModelAway> { hear(link) }.let { it.why to it.until }

    private suspend fun away(vararg events: String) = away(FakeModelLink(oneRead(*events)))

    @Test
    fun withNoTokenTheCallBelongsToTheStandInAndNothingIsSent() = runTest {
        val link = FakeModelLink(oneRead(words("Hi"), STOP))

        val away = assertFailsWith<ModelAway> { model(link) { null }.stream(question).toList() }

        assertEquals("no_token" to Until.TheCall, away.why to away.until)
        assertEquals(0, link.asked.size)
    }

    @Test
    fun aRequestThatAnthropicTurnsDownGivesTheCallToTheStandIn() = runTest {
        for (status in listOf(400, 401, 403, 429, 499)) assertEquals("status_$status" to Until.TheCall, away(failing(ModelLinkRefused(status, "{}"))))
    }

    @Test
    fun aServerThatFailsIsAwayForThisReplyOnly() = runTest {
        for (status in listOf(302, 500, 529)) assertEquals("status_$status" to Until.ThisReply, away(failing(ModelLinkRefused(status, "{}"))))
    }

    @Test
    fun anErrorEventBeforeAnyWordNamesItsType() = runTest {
        assertEquals("overloaded_error" to Until.ThisReply, away(START, error("overloaded_error")))
    }

    @Test
    fun anErrorTypeThatIsNoPlainWordIsCalledError() = runTest {
        for (type in listOf("Two words", "error=1", "")) assertEquals("error" to Until.ThisReply, away(error(type)))
        assertEquals("error" to Until.ThisReply, away("""{"type":"error"}"""))
    }

    @Test
    fun aRefusalWithNoWordsIsAwayAndOneAfterWordsIsABlockedReply() = runTest {
        assertEquals("refusal" to Until.ThisReply, away(START, ending("refusal"), STOP))
        assertEquals(emptyList(), heard)

        hear(FakeModelLink(oneRead(START, words("Well, "), ending("refusal"), STOP)))

        assertEquals(listOf(ModelEvent.Text("Well, "), ModelEvent.Finished(ModelFinish.Blocked)), heard)
    }

    @Test
    fun aLostConnectionOrAReplyThatEndsEarlyOrCannotBeReadIsBroken() = runTest {
        val broken = "broken" to Until.ThisReply

        assertEquals(broken, away(failing(ConnectionLost())))
        assertEquals(broken, away(FakeModelLink(emptyList())))
        assertEquals(broken, away(START, ending("end_turn")))
        assertEquals(broken, away("not json"))
        assertEquals(broken, away("[]"))
    }

    @Test
    fun anErrorInTheSameReadAsWordsLetsTheWordsThroughAndIsNotAway() = runTest {
        val failed = assertFailsWith<AnthropicFailed> { hear(FakeModelLink(oneRead(words("Hi"), error("overloaded_error", "We are busy")))) }

        assertEquals(listOf<ModelEvent>(ModelEvent.Text("Hi")), heard)
        assertFalse("busy" in failed.message.orEmpty(), failed.message)
    }

    @Test
    fun aFailureAfterTheFirstEventGoesThroughAsItIs() = runTest {
        var reads = 0
        val lost = FakeModelLink(oneRead(words("Hi")) + oneRead(words("there"))) { if (++reads == 2) throw ConnectionLost() }

        assertFailsWith<ConnectionLost> { hear(lost) }
        assertFailsWith<AnthropicFailed> { hear(FakeModelLink(oneRead(words("Hi")))) }
        assertFailsWith<AnthropicFailed> { hear(FakeModelLink(oneRead(callStarted("read_freeze_frame", block = 0), error("api_error")))) }
        assertEquals(listOf(ModelEvent.Text("Hi"), ModelEvent.Text("Hi"), ModelEvent.ToolCallStarted), heard)
    }

    @Test
    fun cancellationIsNeverCalledAway() = runTest {
        assertFailsWith<CancellationException> { hear(failing(CancellationException("the user spoke"))) }
        assertFailsWith<CancellationException> { model(failing(CancellationException("the call ended"))).warmUp() }
    }

    @Test
    fun aLimitThatTheTokensMeetGoesThroughAsItIs() = runTest {
        val limited = model(FakeModelLink(emptyList())) { throw DailyLimitReached(null, UsageLimit.TodaysTalk) }

        assertFailsWith<DailyLimitReached> { limited.stream(question).toList() }
        assertFailsWith<DailyLimitReached> { limited.warmUp() }
    }

    @Test
    fun warmingUpWithATokenConnectsToAnthropic() = runTest {
        val link = FakeModelLink(emptyList())

        model(link).warmUp()

        assertEquals(listOf("https://api.anthropic.com/"), link.preconnected)
    }

    @Test
    fun warmingUpWithNoTokenConnectsNowhere() = runTest {
        val link = FakeModelLink(emptyList())

        val away = assertFailsWith<ModelAway> { model(link) { null }.warmUp() }

        assertEquals("no_token" to Until.TheCall, away.why to away.until)
        assertEquals(emptyList(), link.preconnected)
    }

    @Test
    fun aWarmUpThatCannotConnectIsBroken() = runTest {
        val away = assertFailsWith<ModelAway> { model(failing(ConnectionLost())).warmUp() }

        assertEquals("broken" to Until.ThisReply, away.why to away.until)
    }
}

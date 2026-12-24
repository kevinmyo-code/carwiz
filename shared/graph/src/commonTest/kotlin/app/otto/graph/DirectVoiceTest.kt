package app.otto.graph

import app.otto.backend.AppProof
import app.otto.backend.AppProver
import app.otto.backend.Http
import app.otto.backend.HttpAnswer
import app.otto.backend.HttpMethod
import app.otto.backend.HttpRequest
import app.otto.backend.Platform
import app.otto.bedrock.EventFrames
import app.otto.cartesia.CartesiaSockets
import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import app.otto.voice.AudioWindow
import app.otto.voice.BodyPacking
import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.ConsultWhy
import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
import app.otto.voice.ModelEvent
import app.otto.voice.ModelFinish
import app.otto.voice.ModelLink
import app.otto.voice.ModelLinkRefused
import app.otto.voice.ModelMessage
import app.otto.voice.OttoVoice
import app.otto.voice.PastCall
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceVendors
import app.otto.voice.turn.SileroModel
import app.otto.voice.turn.SileroStep
import app.otto.voice.turn.SmartTurnModel
import app.otto.voice.turn.TurnModelLoader
import app.otto.voice.turn.TurnModels
import app.otto.voice.turn.TurnOneModel
import app.otto.voice.turn.TurnOneStep
import app.otto.voicetest.asked
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class DirectVoiceTest {
    private val log = mutableListOf<String>()
    private val sent = mutableListOf<HttpRequest>()
    private val answers = ArrayDeque<HttpAnswer>()
    private val backend = Http { request ->
        sent += request
        answers.removeFirst()
    }
    private val hostsWarmed = mutableListOf<String>()
    private val hostsAsked = mutableListOf<String>()
    private val hostsOutOfReach = mutableSetOf<String>()
    private val refusals = mutableMapOf<String, ModelLinkRefused>()
    private val models = object : ModelLink {
        override suspend fun preconnect(url: String) {
            if (hostOf(url) in hostsOutOfReach) awaitCancellation()
            hostsWarmed += url
        }

        override fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking): Flow<ByteArray> {
            val host = hostOf(url)
            hostsAsked += host
            refusals[host]?.let { refused -> return flow { throw refused } }
            return flowOf(if (host == ANTHROPIC) anthropicAnswer else bedrockAnswer)
        }
    }
    private val anthropicAnswer = listOf(
        """{"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"From Anthropic."}}""",
        """{"type":"message_delta","delta":{"stop_reason":"end_turn"}}""",
        """{"type":"message_stop"}""",
    ).joinToString("") { "data: $it\n\n" }.encodeToByteArray()
    private val bedrockAnswer =
        EventFrames.event("contentBlockDelta", """{"contentBlockIndex":0,"delta":{"text":"From Bedrock."}}""") + EventFrames.event("messageStop", """{"stopReason":"end_turn"}""")
    private val quietModels = object : TurnModelLoader {
        override fun silero(path: String, threads: Int) = SileroModel { _, state -> SileroStep(0f, state) }

        override fun smartTurn(path: String, threads: Int) = SmartTurnModel { 0f }

        override fun turnOne(path: String, threads: Int) = TurnOneModel { _, state -> TurnOneStep(FloatArray(TurnOneModel.FRAMES) { 0.4f }, state) }
    }
    private val unasked = AppProver { error("the backend offered no check") }

    private fun hostOf(url: String) = url.removePrefix("https://").substringBefore("/")

    private fun TestScope.direct(platform: Platform, prover: AppProver = unasked): DirectVoice {
        val links = VendorLinks(models) { _, _ -> CartesiaSockets { _, _ -> error("this test opens no Cartesia socket") } }
        return DirectVoice(backend, "https://otto.test/", links, AppBuild("1.4.2", platform), backgroundScope, prover, VoiceLog {})
    }

    private fun TestScope.vendors(platform: Platform, prover: AppProver = unasked): VoiceVendors =
        direct(platform, prover).vendors(TurnModels(quietModels, backgroundScope), { OttoVoice.Standard }, VoiceLog(log::add))

    @Test
    fun theCallAsksForTheVoicePickedNow() = runTest {
        var picked = OttoVoice.Standard
        val vendors = direct(Platform.Android).vendors(TurnModels(quietModels, backgroundScope), { picked }, VoiceLog {})
        picked = OttoVoice.Singaporean
        assertEquals(OttoVoice.Singaporean, vendors.voice())
    }

    @Test
    fun aDeeperLookGoesToTheBackendOnEitherPhone() = runTest {
        for (platform in Platform.entries) {
            answers += HttpAnswer(201, """{"answer":"A vacuum leak.","reused":false}""")

            val reply = vendors(platform).consultant.consult(ConsultRequest(ConsultWhy.UserAsked, "Why does it shake?", "Civic", listOf("P0171"), "Car: Civic."))

            assertEquals(ConsultReply.Answered("A vacuum leak.", reused = false), reply, "$platform")
            assertEquals(HttpMethod.Post to "https://otto.test/consults", sent.last().let { it.method to it.url }, "$platform")
        }
    }

    @Test
    fun feedbackGoesToTheBackendAndSaysWhichPhoneSentIt() = runTest {
        for (platform in Platform.entries) {
            answers += HttpAnswer(201, "")

            val outcome = vendors(platform).feedback.send(Feedback.Suggestion("Show the oil life.", "I wish it showed oil life"))

            assertEquals(FeedbackSent.Sent, outcome, "$platform")
            assertEquals(HttpMethod.Post to "https://otto.test/feedback", sent.last().let { it.method to it.url }, "$platform")
            assertContains(checkNotNull(sent.last().json), "\"${platform.wire}\"", message = "$platform")
        }
    }

    @Test
    fun aTypedReportGoesToTheSameFeedbackEndpointAsTheCalls() = runTest {
        for (platform in Platform.entries) {
            answers += HttpAnswer(201, "")

            val outcome = direct(platform).feedback.send(Feedback.Problem("It froze.", "It froze.", turnMarks = emptyList()))

            assertEquals(FeedbackSent.Sent, outcome, "$platform")
            assertEquals(HttpMethod.Post to "https://otto.test/feedback", sent.last().let { it.method to it.url }, "$platform")
            assertContains(checkNotNull(sent.last().json), "\"turn_marks\":[]", message = "$platform")
        }
    }

    @Test
    fun anAppTheBackendCannotConfirmStopsEveryVendorThatNeedsAKey() = runTest {
        val refusal = HttpAnswer(403, """{"why":"app_check",$OFFER}""")
        val refused = vendors(Platform.Iphone) { AppProof.Missing("app_attest_unsupported", tryAgain = false) }

        for (warmUp in listOf<suspend () -> Unit>(refused.speechToText::warmUp, refused.model::warmUp, refused.textToSpeech::warmUp)) {
            answers += listOf(refusal, HttpAnswer(200, """{"outcome":"undecided"}"""), refusal)

            assertEquals(AccountStop.AppUnconfirmed, assertFailsWith<AccountRefused> { warmUp() }.stop)
        }
    }

    @Test
    fun aCheckThatNeverEndsHoldsUpNoVendor() = runTest {
        answers += HttpAnswer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"},$OFFER}""")
        val asked = mutableListOf<String>()
        val vendors = vendors(Platform.Android) { nonce ->
            asked += nonce
            awaitCancellation()
        }

        vendors.model.warmUp()

        assertEquals(listOf("https://bedrock-runtime.us-east-2.amazonaws.com/"), hostsWarmed)
        assertEquals(0, currentTime)
        runCurrent()
        assertEquals(listOf("the-nonce"), asked)
    }

    @Test
    fun aCallListensForTheEndOfATurnWithTheBundledListener() = runTest {
        val models = TurnModels(quietModels, backgroundScope)
        models.turnOne.await()
        val listener = checkNotNull(direct(Platform.Android).vendors(models, { OttoVoice.Standard }, VoiceLog {}).turnListener)

        assertTrue(listener.startTurn())
        listener.hear(AudioWindow(ShortArray(AudioWindow.SAMPLES), TimeSource.Monotonic.markNow()))
        assertEquals(0.4f, listener.overScore())
    }

    @Test
    fun anthropicAnswersWhenTheBackendGaveItsToken() = runTest {
        answers += HttpAnswer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"},"anthropic":{"token":"a"}}""")
        val model = vendors(Platform.Android).model

        model.warmUp()

        assertEquals(listOf(ModelEvent.Text("From Anthropic."), ModelEvent.Finished(ModelFinish.Stop)), model.stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList())
        assertEquals(listOf("https://api.anthropic.com/"), hostsWarmed)
        assertEquals(listOf(ANTHROPIC), hostsAsked)
    }

    @Test
    fun bedrockAnswersTheSameTurnWhenTheBackendGaveNoAnthropicToken() = runTest {
        answers += HttpAnswer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"}}""")

        val heard = vendors(Platform.Android).model.stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList()

        assertEquals(listOf(ModelEvent.Text("From Bedrock."), ModelEvent.Finished(ModelFinish.Stop)), heard)
        assertEquals(listOf("bedrock-runtime.us-east-2.amazonaws.com"), hostsAsked)
        assertContains(log, "model_stand_in why=no_token for=call")
        assertEquals(1, sent.size)
    }

    @Test
    fun anAnthropicAccountOutOfCreditsIsReportedWhileBedrockAnswersEvenWhenTheCallEndsAtOnce() = runTest {
        answers += HttpAnswer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"},"anthropic":{"token":"a"}}""")
        answers += HttpAnswer(204, "")
        refusals[ANTHROPIC] = ModelLinkRefused(402, "")

        val firstWords = vendors(Platform.Android).model.stream(asked(listOf(ModelMessage.UserSaid("Hi")))).first()
        runCurrent()

        assertEquals(ModelEvent.Text("From Bedrock."), firstWords)
        assertEquals(STOPS_URL to """{"service":"anthropic","reason":"credits"}""", sent.last().let { it.url to it.json })
    }

    @Test
    fun anAccountThatEndsACallOrRefusesTheNotesAfterItIsReportedOnEitherPhone() = runTest {
        refusals["bedrock-runtime.us-east-2.amazonaws.com"] = ModelLinkRefused(402, "")
        for (platform in Platform.entries) {
            answers += listOf(HttpAnswer(204, ""), HttpAnswer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"}}"""), HttpAnswer(204, ""))
            sent.clear()
            val direct = direct(platform)

            direct.vendors(TurnModels(quietModels, backgroundScope), { OttoVoice.Standard }, VoiceLog {}).accounts.stopped(AccountStop.CartesiaCredits)
            runCurrent()
            direct.distiller(VoiceLog {}).distill(PastCall(Instant.fromEpochSeconds(0), "Civic", 1.minutes, emptyList()), emptyList(), emptyList(), emptyList())
            runCurrent()

            val reported = sent.filter { it.url == STOPS_URL }.map { it.json }
            assertEquals(listOf<String?>("""{"service":"cartesia","reason":"credits"}""", """{"service":"bedrock","reason":"credits"}"""), reported, "$platform")
        }
    }

    @Test
    fun aPhoneThatCannotReachAnthropicStartsTheCallOnBedrockAfterThreeSeconds() = runTest {
        answers += HttpAnswer(201, """{"expires_in":3600,"cartesia":{"token":"c"},"bedrock":{"key":"b","region":"us-east-2"},"anthropic":{"token":"a"}}""")
        hostsOutOfReach += ANTHROPIC
        val model = vendors(Platform.Android).model

        model.warmUp()

        assertEquals(3_000L, currentTime)
        assertEquals(listOf("https://bedrock-runtime.us-east-2.amazonaws.com/"), hostsWarmed)
        assertEquals(listOf(ModelEvent.Text("From Bedrock."), ModelEvent.Finished(ModelFinish.Stop)), model.stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList())
        assertEquals(listOf("bedrock-runtime.us-east-2.amazonaws.com"), hostsAsked)
        assertContains(log, "model_stand_in why=slow for=call")
    }

    @Test
    fun aCallNamesItsVendorsWhenItStarts() = runTest {
        vendors(Platform.Android)

        assertEquals(
            "voice vendors stt=ink-2 model=claude-haiku-5-5 model_route=anthropic stand_in=us.anthropic.claude-haiku-4-5-20251001-v1:0 stand_in_route=bedrock tts=sonic-3.6 route=direct voice=standard",
            log.single(),
        )
    }

    @Test
    fun homeWarmsAnthropicWhenTheBackendSaysItIsReadyAndBedrockOtherwise() = runTest {
        answers += HttpAnswer(200, """{"bedrock":{"region":"eu-west-1"},"anthropic":{"ready":true}}""")
        answers += HttpAnswer(200, """{"bedrock":{"region":"eu-west-1"}}""")
        val home = direct(Platform.Android).preconnect { true }

        repeat(2) { home.preconnect() }

        assertEquals(listOf("https://api.anthropic.com/", "https://bedrock-runtime.eu-west-1.amazonaws.com/"), hostsWarmed)
    }

    private companion object {
        const val STOPS_URL = "https://otto.test/account_stops"
        const val ANTHROPIC = "api.anthropic.com"
        const val OFFER = """"app_check":{"challenge":"the-challenge","nonce":"the-nonce"}"""
    }
}

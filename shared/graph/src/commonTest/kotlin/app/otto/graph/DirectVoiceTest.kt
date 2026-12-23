package app.otto.graph

import app.otto.backend.AppProof
import app.otto.backend.AppProver
import app.otto.backend.Http
import app.otto.backend.HttpAnswer
import app.otto.backend.HttpMethod
import app.otto.backend.HttpRequest
import app.otto.backend.Platform
import app.otto.bedrock.ConverseStream
import app.otto.cartesia.CartesiaSockets
import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import app.otto.voice.AudioWindow
import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.ConsultWhy
import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
import app.otto.voice.OttoVoice
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceVendors
import app.otto.voice.turn.SileroModel
import app.otto.voice.turn.SileroStep
import app.otto.voice.turn.SmartTurnModel
import app.otto.voice.turn.TurnModelLoader
import app.otto.voice.turn.TurnModels
import app.otto.voice.turn.TurnOneModel
import app.otto.voice.turn.TurnOneStep
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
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
    private val warmedRegions = mutableListOf<String>()
    private val noBedrock = object : ConverseStream {
        override suspend fun preconnect(url: String) {
            warmedRegions += url.substringAfter("bedrock-runtime.").substringBefore(".")
        }

        override fun chunks(url: String, headers: Map<String, String>, body: String): Flow<ByteArray> = emptyFlow()
    }
    private val quietModels = object : TurnModelLoader {
        override fun silero(path: String, threads: Int) = SileroModel { _, state -> SileroStep(0f, state) }

        override fun smartTurn(path: String, threads: Int) = SmartTurnModel { 0f }

        override fun turnOne(path: String, threads: Int) = TurnOneModel { _, state -> TurnOneStep(FloatArray(TurnOneModel.FRAMES) { 0.4f }, state) }
    }
    private val unasked = AppProver { error("the backend offered no check") }

    private fun TestScope.direct(platform: Platform, prover: AppProver = unasked): DirectVoice {
        val links = VendorLinks(noBedrock) { _, _ -> CartesiaSockets { _, _ -> error("this test opens no Cartesia socket") } }
        return DirectVoice(backend, "https://otto.test/", links, AppBuild("1.4.2", platform), backgroundScope, prover, VoiceLog {})
    }

    private fun TestScope.vendors(platform: Platform, prover: AppProver = unasked): VoiceVendors =
        direct(platform, prover).vendors(TurnModels(quietModels, backgroundScope), { OttoVoice.Standard }, VoiceLog(log::add))

    @Test
    fun theVendorsLineNamesTheVoice() = runTest {
        vendors(Platform.Android)
        assertContains(log.single(), "voice=standard")
    }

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

        assertEquals(listOf("us-east-2"), warmedRegions)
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

    private companion object {
        const val OFFER = """"app_check":{"challenge":"the-challenge","nonce":"the-nonce"}"""
    }
}

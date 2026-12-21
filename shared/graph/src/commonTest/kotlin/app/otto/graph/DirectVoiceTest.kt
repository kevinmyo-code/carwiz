package app.otto.graph

import app.otto.backend.Http
import app.otto.backend.HttpAnswer
import app.otto.backend.HttpMethod
import app.otto.backend.HttpRequest
import app.otto.backend.Platform
import app.otto.bedrock.ConverseStream
import app.otto.cartesia.CartesiaSockets
import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.ConsultWhy
import app.otto.voice.Feedback
import app.otto.voice.FeedbackSent
import app.otto.voice.VoiceLog
import app.otto.voice.VoiceVendors
import app.otto.voice.turn.SileroModel
import app.otto.voice.turn.SileroStep
import app.otto.voice.turn.SmartTurnModel
import app.otto.voice.turn.TurnModelLoader
import app.otto.voice.turn.TurnModels
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DirectVoiceTest {
    private val sent = mutableListOf<HttpRequest>()
    private val answers = ArrayDeque<HttpAnswer>()
    private val backend = Http { request ->
        sent += request
        answers.removeFirst()
    }
    private val noBedrock = object : ConverseStream {
        override suspend fun preconnect(url: String) = error("this test opens no Bedrock connection")

        override fun chunks(url: String, headers: Map<String, String>, body: String): Flow<ByteArray> = emptyFlow()
    }
    private val quietModels = object : TurnModelLoader {
        override fun silero(path: String, threads: Int) = SileroModel { _, state -> SileroStep(0f, state) }

        override fun smartTurn(path: String, threads: Int) = SmartTurnModel { 0f }
    }

    private fun TestScope.direct(platform: Platform): DirectVoice {
        val links = VendorLinks(noBedrock) { _, _ -> CartesiaSockets { _, _ -> error("this test opens no Cartesia socket") } }
        return DirectVoice(backend, "https://otto.test/", links, AppBuild("1.4.2", platform), backgroundScope)
    }

    private fun TestScope.vendors(platform: Platform): VoiceVendors = direct(platform).vendors(TurnModels(quietModels, backgroundScope), VoiceLog {})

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
}

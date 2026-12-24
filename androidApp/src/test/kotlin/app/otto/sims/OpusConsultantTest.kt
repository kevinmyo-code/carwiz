package app.otto.sims

import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.ConsultWhy
import app.otto.voice.ModelLinkRefused
import app.otto.voicetest.FakeModelLink
import java.io.File
import java.net.SocketTimeoutException
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class OpusConsultantTest {
    private val key = "example-key-123"
    private val request = ConsultRequest(ConsultWhy.UserAsked, "Is it the coil?", "2014 Example Hatch", listOf("P0302"), "Codes: P0302.\nMiles: 91,000.")
    private val meter = SpendMeter(NanoUsd.ofUsd(1.0))

    private fun reply(stop: String, text: String) =
        """{"model":"claude-opus-5-6","content":[{"type":"thinking","thinking":"hm"},{"type":"text","text":"$text"}],"stop_reason":"$stop","usage":{"input_tokens":1000,"output_tokens":200}}"""

    private fun consultant(link: FakeModelLink, meter: SpendMeter = this.meter) = OpusConsultant(link, key, OpusConsult.fromBackend(), TalkBudget(meter))

    private fun answering(body: String) = FakeModelLink(body.encodeToByteArray().toList().chunked(50).map { it.toByteArray() })

    private suspend fun failed(link: FakeModelLink): String = assertIs<ConsultReply.Failed>(consultant(link).consult(request)).reason

    @Test
    fun theRequestIsTheOneThatTheBackendSends() = runTest {
        val link = answering(reply("end_turn", "Swap the coil."))
        assertEquals(ConsultReply.Answered("Swap the coil.", reused = false), consultant(link).consult(request))

        val asked = link.asked.single()
        assertEquals("https://api.anthropic.com/v1/messages", asked.url)
        assertEquals(mapOf("content-type" to "application/json", "x-api-key" to key, "anthropic-version" to "2026-10-21", "anthropic-beta" to "server-side-fallback-2026-07-01"), asked.headers)
        val body = Json.parseToJsonElement(asked.body).jsonObject
        assertEquals(setOf("model", "max_tokens", "system", "messages", "output_config", "fallbacks"), body.keys)
        assertEquals("claude-opus-5-6", body.text("model"))
        assertEquals(8_192, body.whole("max_tokens"))
        assertEquals("default", body.text("fallbacks"))
        assertEquals("low", body.getValue("output_config").jsonObject.text("effort"))
        val system = body.text("system")
        assertTrue(system.startsWith("You are a master automotive technician") && system.endsWith("No lists, no markdown."), system)
        val message = body.getValue("messages").jsonArray.single().jsonObject
        assertEquals("user", message.text("role"))
        assertEquals("Codes: P0302.\nMiles: 91,000.\n\nOwner asks: Is it the coil?", message.getValue("content").jsonPrimitive.content)
        assertFalse(key in asked.body)
    }

    @Test
    fun thePromptAndTheFieldsAreStillTheBackends() {
        val ask = File(System.getProperty(OpusConsult.ASK_PROPERTY)).readText()
        assertContains(ask, """def prompt = "#{facts}\n\nOwner asks: #{question.presence || "What is wrong with my car?"}"""")
        val consult = File(System.getProperty(OpusConsult.CONSULT_PROPERTY)).readText().substringAfter("def request_body(prompt)").substringBefore(".to_json")
        assertEquals(listOf("model", "max_tokens", "system", "messages", "output_config", "fallbacks"), Regex("""^ {6}(\w+):""", RegexOption.MULTILINE).findAll(consult).map { it.groupValues[1] }.toList())
    }

    @Test
    fun aBlankQuestionAsksWhatIsWrong() = runTest {
        val link = answering(reply("end_turn", "It is the coil."))
        consultant(link).consult(request.copy(question = ""))
        assertContains(link.asked.single().body, "Owner asks: What is wrong with my car?")
    }

    @Test
    fun aRefusalOrACutOffAnswerIsAFailedLook() = runTest {
        assertEquals("stop_reason=refusal with no answer", failed(answering(reply("refusal", ""))))
        assertEquals("stop_reason=max_tokens with a cut off answer", failed(answering(reply("max_tokens", "It is the"))))
        assertEquals("anthropic answered something that is not a JSON object", failed(answering("<html>")))
    }

    @Test
    fun aTurnedDownRequestFailsWithItsStatusAndNeverShowsTheKey() = runTest {
        val reason = failed(FakeModelLink(emptyList()).apply { failure = ModelLinkRefused(401, "invalid x-api-key $key") })
        assertContains(reason, "401")
        assertFalse(key in reason, reason)
    }

    @Test
    fun aLostConnectionFailsTheLookAndCountsAsTheWorstCase() = runTest {
        assertContains(failed(FakeModelLink(emptyList()).apply { failure = SocketTimeoutException("timeout") }), "SocketTimeoutException")
        assertTrue(meter.spent > NanoUsd.ofUsd(0.16), "${meter.spent}")
    }

    @Test
    fun anAnswerIsPricedAsOpus() = runTest {
        consultant(answering(reply("end_turn", "Swap the coil."))).consult(request)
        assertEquals(NanoUsd(1000 * 4_000L + 200 * 20_000L), meter.spent)
    }
}

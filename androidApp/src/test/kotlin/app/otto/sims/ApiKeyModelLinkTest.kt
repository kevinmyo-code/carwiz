package app.otto.sims

import app.otto.anthropic.AnthropicLanguageModel
import app.otto.voice.ModelMessage
import app.otto.voice.VoiceLog
import app.otto.voicetest.FakeModelLink
import app.otto.voicetest.asked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ApiKeyModelLinkTest {
    @Test
    fun anthropicGetsTheApiKeyInItsOwnHeaderAndNoBearerToken() = runTest {
        val stop = """data: {"type":"message_stop"}""" + "\n\n"
        val inner = FakeModelLink(listOf(stop.encodeToByteArray()))
        val model = AnthropicLanguageModel(ApiKeyModelLink(inner), { "sk-ant-example" }, TestTimeSource(), VoiceLog {})

        model.stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList()

        val headers = inner.asked.single().headers
        assertEquals("sk-ant-example", headers["x-api-key"])
        assertFalse(headers.keys.any { it.equals("Authorization", ignoreCase = true) }, "sent ${headers.keys}")
    }
}

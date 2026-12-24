package app.otto.sims

import app.otto.anthropic.AnthropicRoute
import app.otto.voice.ConsultRequest
import java.io.File
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

class OpusConsult(consult: RubyConstants, ask: RubyConstants) {
    private val model = consult.text("MODEL")
    private val version = consult.text("VERSION")
    private val beta = consult.text("BETA")
    private val effort = consult.text("EFFORT")
    private val fallbacks = consult.text("FALLBACKS")
    private val maxTokens = consult.whole("MAX_TOKENS")
    private val instruction = ask.text("INSTRUCTION")

    val url = AnthropicRoute.HOST.trimEnd('/') + consult.text("PATH")
    val answered = consult.text("ANSWERED")
    val openTimeoutS = consult.whole("OPEN_TIMEOUT_S").toLong()
    val readTimeoutS = consult.whole("READ_TIMEOUT_S").toLong()

    fun headers(key: String): Map<String, String> =
        mapOf("content-type" to "application/json", "x-api-key" to key, "anthropic-version" to version, "anthropic-beta" to beta)

    fun body(request: ConsultRequest): JsonObject = buildJsonObject {
        put("model", model)
        put("max_tokens", maxTokens)
        put("system", instruction)
        putJsonArray("messages") {
            addJsonObject {
                put("role", "user")
                put("content", "${request.facts}\n\nOwner asks: ${request.question.ifBlank { "What is wrong with my car?" }}")
            }
        }
        putJsonObject("output_config") { put("effort", effort) }
        put("fallbacks", fallbacks)
    }

    companion object {
        const val CONSULT_PROPERTY = "otto.consult.opus"
        const val ASK_PROPERTY = "otto.consult.ask"

        fun fromBackend() = OpusConsult(constants(CONSULT_PROPERTY), constants(ASK_PROPERTY))

        private fun constants(property: String) = RubyConstants(File(requireNotNull(System.getProperty(property)) { "the test task sets $property to a Ruby file of the backend" }))
    }
}

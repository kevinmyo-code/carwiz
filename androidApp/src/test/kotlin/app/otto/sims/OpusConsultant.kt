package app.otto.sims

import app.otto.voice.ConsultReply
import app.otto.voice.ConsultRequest
import app.otto.voice.Consultant
import app.otto.voice.ModelLink
import app.otto.voice.ModelLinkRefused
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

class OpusConsultant(private val link: ModelLink, private val key: String, private val consult: OpusConsult, private val budget: TalkBudget) : Consultant {
    override suspend fun consult(request: ConsultRequest): ConsultReply {
        val body = consult.body(request).toString()
        return try {
            budget.spending(PricedRequest.of(body)) { bill ->
                val reply = whole(body)
                bill.cost = (reply?.get("usage") as? JsonObject)?.let { ModelPrices.of("claude-opus-5-6").cost(tokens(it)) }
                reply?.let(::answer) ?: ConsultReply.Failed("anthropic answered something that is not a JSON object")
            }
        } catch (refused: ModelLinkRefused) {
            ConsultReply.Failed("anthropic answered ${refused.status}: ${refused.message.orEmpty().replace(key, "[key]")}")
        } catch (down: IOException) {
            ConsultReply.Failed("anthropic gave no answer: ${down::class.simpleName}")
        } catch (refused: SpendCapReached) {
            ConsultReply.Failed(refused.message.orEmpty())
        }
    }

    private suspend fun whole(body: String): JsonObject? {
        val answer = ByteArrayOutputStream()
        link.chunks(consult.url, consult.headers(key), body).collect(answer::write)
        return try {
            Json.parseToJsonElement(answer.toByteArray().decodeToString()) as? JsonObject
        } catch (unreadable: SerializationException) {
            null
        }
    }

    private fun answer(reply: JsonObject): ConsultReply {
        val stop = reply.words("stop_reason")
        val text = (reply["content"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
            .filter { it.words("type") == "text" }.mapNotNull { it.words("text") }.joinToString("").trim()
        return when {
            text.isEmpty() -> ConsultReply.Failed("stop_reason=$stop with no answer")
            stop != consult.answered -> ConsultReply.Failed("stop_reason=$stop with a cut off answer")
            else -> ConsultReply.Answered(text, reused = false)
        }
    }

    private fun tokens(usage: JsonObject) = TokensUsed(
        input = usage.count("input_tokens"),
        cacheWrite = usage.count("cache_creation_input_tokens"),
        cacheRead = usage.count("cache_read_input_tokens"),
        output = usage.count("output_tokens"),
    )

    private fun JsonObject.words(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.count(name: String): Int = (this[name] as? JsonPrimitive)?.intOrNull ?: 0
}

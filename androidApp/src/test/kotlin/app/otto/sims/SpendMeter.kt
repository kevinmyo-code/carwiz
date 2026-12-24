package app.otto.sims

import app.otto.voice.ModelLinkRefused
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

class SpendCapReached(message: String) : Exception(message)

class PricedRequest private constructor(val model: String, val worst: NanoUsd) {
    companion object {
        private const val FEWEST_BYTES_A_TOKEN = 2

        fun of(body: String): PricedRequest {
            val request = Json.parseToJsonElement(body).jsonObject
            val model = request.text("model")
            val mostInput = body.encodeToByteArray().size / FEWEST_BYTES_A_TOKEN
            return PricedRequest(model, ModelPrices.of(model).cost(TokensUsed(input = 0, cacheWrite = mostInput, cacheRead = 0, output = request.whole("max_tokens"))))
        }
    }
}

class SpendMeter(val cap: NanoUsd) {
    private data class Books(val spent: Map<String, NanoUsd> = emptyMap(), val held: NanoUsd = NanoUsd.NONE) {
        val total: NanoUsd get() = spent.values.fold(NanoUsd.NONE, NanoUsd::plus)
    }

    private val books = MutableStateFlow(Books())

    val spent: NanoUsd get() = books.value.total

    suspend fun hold(request: PricedRequest) {
        while (true) {
            val now = books.value
            if (now.total + request.worst > cap) throw SpendCapReached("$spent of the $cap cap is spent, and one more ${request.model} request could cost ${request.worst}")
            val fits = now.total + now.held + request.worst <= cap
            if (fits && books.compareAndSet(now, now.copy(held = now.held + request.worst))) return
            if (!fits) books.first { it != now }
        }
    }

    fun settle(request: PricedRequest, used: TokensUsed?) {
        val cost = used?.let(ModelPrices.of(request.model)::cost) ?: request.worst
        books.update { it.copy(spent = it.spent + (request.model to (it.spent[request.model] ?: NanoUsd.NONE) + cost), held = it.held - request.worst) }
    }

    fun json(): JsonObject {
        val now = books.value
        return buildJsonObject {
            put("cap_usd", cap.usd)
            put("spent_usd", now.total.usd)
            putJsonObject("by_model") { now.spent.forEach { (model, spent) -> put(model, spent.usd) } }
        }
    }
}

class Bill {
    var used: TokensUsed? = null
}

class TalkBudget(private val meter: SpendMeter) {
    @Volatile
    var refusal: SpendCapReached? = null
        private set

    suspend fun <T> spending(body: String, send: suspend (Bill) -> T): T {
        val request = PricedRequest.of(body)
        hold(request)
        val bill = Bill()
        try {
            return send(bill)
        } catch (refused: ModelLinkRefused) {
            bill.used = TokensUsed.NONE
            throw refused
        } finally {
            meter.settle(request, bill.used)
        }
    }

    private suspend fun hold(request: PricedRequest) = try {
        meter.hold(request)
    } catch (refused: SpendCapReached) {
        refusal = refused
        throw refused
    } catch (waited: CancellationException) {
        refusal = SpendCapReached("other requests held the rest of the ${meter.cap} cap for so long that this talk's request gave up")
        throw waited
    }
}

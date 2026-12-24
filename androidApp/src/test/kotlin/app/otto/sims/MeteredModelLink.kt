package app.otto.sims

import app.otto.anthropic.MessagesReply
import app.otto.anthropic.ServerSentEvents
import app.otto.voice.BodyPacking
import app.otto.voice.ModelEvent
import app.otto.voice.ModelLink
import app.otto.voice.ModelUsage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class MeteredModelLink(private val link: ModelLink, private val budget: TalkBudget) : ModelLink by link {
    override fun chunks(url: String, headers: Map<String, String>, body: String, packing: BodyPacking): Flow<ByteArray> = flow {
        val request = PricedRequest.of(body)
        budget.spending(request) { bill ->
            val events = ServerSentEvents()
            val reply = MessagesReply()
            link.chunks(url, headers, body, packing).collect { bytes ->
                val finished = events.feed(bytes).flatMap(reply::take).any { it is ModelEvent.Finished }
                if (finished) bill.cost = reply.usage?.let { ModelPrices.of(request.what).cost(tokens(it)) }
                emit(bytes)
            }
        }
    }

    private fun tokens(usage: ModelUsage) =
        TokensUsed(input = usage.prompt - usage.cached - usage.cacheWrite, cacheWrite = usage.cacheWrite, cacheRead = usage.cached, output = usage.output)
}

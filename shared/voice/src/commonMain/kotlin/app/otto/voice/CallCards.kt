package app.otto.voice

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CallCards {
    private val held = MutableStateFlow(CardDeck.Empty)
    val deck: StateFlow<CardDeck> = held.asStateFlow()

    fun ottoSaid(words: String, car: CarSnapshot) = held.update { deck ->
        CodeMention.named(words, car).fold(deck.ownedBy(CardOwner.of(car))) { next, code -> next.showing(CallCard.TroubleCode(code.code, code.meaning)) }
    }

    fun toolRan(call: ModelEvent.ToolCall, live: LiveWindow, words: String) {
        if (call.name !in READS_LIVE) return
        val series = GaugeLook.named(live, words) ?: return
        held.update { it.showing(CallCard.Gauge(series.name, GaugeLook.of(live, series.name))) }
    }

    suspend fun keepFresh(live: () -> LiveWindow, car: () -> CarSnapshot) {
        while (true) {
            delay(REFRESH)
            held.update { it.ownedBy(CardOwner.of(car())).refreshed(live()) }
        }
    }

    fun ended() = held.update { it.ended() }

    private companion object {
        val REFRESH = 1.seconds
        val READS_LIVE = setOf(OttoTool.SummarizeLiveData.toolName)
    }
}

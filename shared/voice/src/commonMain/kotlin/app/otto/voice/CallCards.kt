package app.otto.voice

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class CallCards {
    private val held = MutableStateFlow(CardDeck.Empty)
    val deck: StateFlow<CardDeck> = held.asStateFlow()

    fun show(arguments: Map<String, String>, car: CarSnapshot, live: LiveWindow): String =
        when (val found = CardLookup.find(arguments, car, live)) {
            is CardLookup.Found.Card -> {
                held.update { it.showing(found.card) }
                "The card for ${found.card.subject} is on the user's screen. It shows only what the car reported."
            }
            is CardLookup.Found.Not -> found.told
        }

    suspend fun keepFresh(live: () -> LiveWindow) {
        held.map { deck -> deck.cards.any { it is CallCard.Gauge } }.distinctUntilChanged().collectLatest { gauges ->
            while (gauges) {
                delay(REFRESH)
                held.update { it.refreshed(live()) }
            }
        }
    }

    private companion object {
        val REFRESH = 1.seconds
    }
}

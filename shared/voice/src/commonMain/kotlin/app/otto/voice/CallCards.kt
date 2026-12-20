package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.model.newestFirst
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CallCards {
    private val held = MutableStateFlow(CardDeck.Empty)
    val deck: StateFlow<CardDeck> = held.asStateFlow()

    private var codes = HeardCodes.TurnStart
    private var gaugeThisTurn = false

    fun turnStarted() {
        codes = HeardCodes.TurnStart
        gaugeThisTurn = false
    }

    fun userSaid(words: String, on: CarOnCall, units: Units, leaks: (CarDetails) -> LeakMap? = { null }) {
        FreezeFrameTalk.asked(words, on.car)?.let { showFrame(it, on.owner) }
        if (LeakHuntAsk.asked(words)) leaks(on.car.details)?.let { toolShowed(CallCard.LeakHunt(it), on.owner) }
        if (!ServiceHistoryAsk.asked(words)) return
        val log = on.car.ownSetup?.log ?: return
        held.update { it.ownedBy(on.owner).showing(CallCard.ServiceHistory(log.newestFirst(), units)) }
    }

    fun ottoSaid(words: String, from: Int, on: CarOnCall) {
        settle { deck -> codes.said(deck, words, from, on) }
        FreezeFrameTalk.told(words, on.car)?.let { showFrame(it, on.owner) }
        AdapterTalk.told(words).forEach { pick -> held.update { it.showing(CallCard.Adapter(pick)) } }
    }

    fun heard(chars: Int) = settle { deck -> codes.heard(deck, chars) }

    private fun settle(step: (CardDeck) -> Pair<CardDeck, HeardCodes>) {
        while (true) {
            val deck = held.value
            val (next, heard) = step(deck)
            if (held.compareAndSet(deck, next)) {
                codes = heard
                return
            }
        }
    }

    fun toolRan(call: ModelEvent.ToolCall, live: LiveWindow, words: String) {
        if (call.name in READS_LIVE) showGauge(live, words)
    }

    fun toolShowed(card: CallCard, owner: CardOwner) = held.update { it.ownedBy(owner).showing(card) }

    fun answeredFromLive(live: LiveWindow, words: String) {
        if (!gaugeThisTurn && live.state is LiveState.Sampling) showGauge(live, words)
    }

    private fun showGauge(live: LiveWindow, words: String) {
        val series = GaugeLook.named(live, words) ?: return
        gaugeThisTurn = true
        held.update { it.showing(CallCard.Gauge(series.name, GaugeLook.of(live, series.name))) }
    }

    private fun showFrame(saved: StoredFrame.Frame, owner: CardOwner) = held.update { deck ->
        val owned = deck.ownedBy(owner)
        owned.showing(owned.cards.firstOrNull { it is CallCard.FreezeFrame } ?: CallCard.FreezeFrame(saved))
    }

    suspend fun keepFresh(live: () -> LiveWindow, owner: () -> CardOwner) {
        while (true) {
            delay(REFRESH)
            held.update { it.ownedBy(owner()).refreshed(live()) }
        }
    }

    fun ended() = held.update { it.ended() }

    private companion object {
        val REFRESH = 1.seconds
        val READS_LIVE = setOf(OttoTool.SummarizeLiveData.toolName)
    }
}

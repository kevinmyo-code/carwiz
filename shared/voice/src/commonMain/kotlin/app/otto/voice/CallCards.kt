package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.TimeZone

class CallCards {
    private val held = MutableStateFlow(CardDeck.Empty)
    val deck: StateFlow<CardDeck> = held.asStateFlow()

    private var codes = HeardCodes.TurnStart
    private var gaugeThisTurn = false
    private var savedThisTurn = false
    private var heardChars = 0
    private val spoken = SpokenCards()

    fun turnStarted() {
        codes = HeardCodes.TurnStart
        gaugeThisTurn = false
        savedThisTurn = false
        heardChars = 0
        spoken.turnStarted()
    }

    internal fun opened(opening: Opening, on: CarOnCall, recall: Recall, units: Units, zone: TimeZone) {
        val card = if (opening is Opening.TellsBuild) CarCards.ofCar(on.car, units) else OpenProblemCard.of(opening, on.car, recall, zone)
        card?.let { toolShowed(it, on.owner) }
    }

    fun userSaid(words: String, on: CarOnCall, units: Units, leaks: (CarDetails) -> LeakMap? = { null }) {
        FreezeFrameTalk.asked(words, on.car)?.let { showFrame(it, on.owner) }
        if (LeakHuntAsk.asked(words)) leaks(on.car.details)?.let { toolShowed(CallCard.LeakHunt(it), on.owner) }
        ServiceTalk.asked(words, on.car, units)?.let { toolShowed(it, on.owner) }
    }

    internal fun ottoSaid(words: String, from: Int, on: CarOnCall, brought: List<SpokenCard> = emptyList()) {
        settle { deck -> codes.said(deck, words, from, on) }
        FreezeFrameTalk.told(words, on.car)?.let { showFrame(it, on.owner) }
        AdapterTalk.told(words).forEach { pick -> held.update { it.showing(CallCard.Adapter(pick)) } }
        spoken.said(brought, from, on.owner)
        showSpoken()
    }

    fun heard(chars: Int) {
        settle { deck -> codes.heard(deck, chars) }
        heardChars = chars
        showSpoken()
    }

    private fun showSpoken() = spoken.heard(heardChars, held.value.owner).forEach { card ->
        when (card) {
            is CallCard.Gauge -> if (!gaugeThisTurn) showGauge(card)
            else -> if (!savedThisTurn) held.update { it.showing(card) }
        }
    }

    internal fun codesToClear(codes: List<String>, on: CarOnCall) {
        val stored = on.car.codesRead.filter { it.code in codes }
        held.update { deck -> stored.fold(deck.ownedBy(on.owner)) { next, code -> next.showing(CallCard.TroubleCode(code.code, code.meaning, code.pendingOnly)) } }
    }

    internal fun codesCleared(cleared: ClearedCard, owner: CardOwner) =
        held.update { deck -> cleared.gone.fold(deck.ownedBy(owner), CardDeck::without).showing(cleared.card) }

    internal fun carChanged(card: CallCard, owner: CardOwner) {
        savedThisTurn = savedThisTurn || card is CallCard.ServiceHistory
        toolShowed(card, owner)
    }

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
        showGauge(CallCard.Gauge(series.name, GaugeLook.of(live, series.name)))
    }

    private fun showGauge(card: CallCard.Gauge) {
        gaugeThisTurn = true
        held.update { it.showing(card) }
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

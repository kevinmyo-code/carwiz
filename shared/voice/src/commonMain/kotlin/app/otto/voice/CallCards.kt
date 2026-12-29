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

class CallCards(private val linesNow: () -> Int = { 0 }, private val voice: () -> OttoVoice = { OttoVoice.Standard }) {
    private val held = MutableStateFlow(CardDeck.Empty)
    val deck: StateFlow<CardDeck> = held.asStateFlow()

    private var codes = HeardCodes.TurnStart
    private var gaugeThisTurn = false
    private var shownThisTurn = false
    private var heardChars = 0
    private val spoken = SpokenCards()

    fun turnStarted() {
        codes = HeardCodes.TurnStart
        gaugeThisTurn = false
        shownThisTurn = false
        heardChars = 0
        spoken.turnStarted()
        useVoicesWords()
    }

    private fun useVoicesWords() = held.update { it.copy(voice = voice()) }

    internal fun opened(opening: Opening, on: CarOnCall, recall: Recall, units: Units, zone: TimeZone) {
        val card = when (opening) {
            is Opening.OttoAsks -> null
            is Opening.UserLeads -> OpenProblemCard.of(opening.followUp, on.car, recall, zone)
            is Opening.TellsBuild -> OpenProblemCard.of(opening.question, on.car, recall, zone) ?: CarCards.ofCar(on.car, units)
        }
        useVoicesWords()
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
            is CallCard.Gauge -> if (!gaugeThisTurn && held.value.shown !is CallCard.GuidedTest) showGauge(card)
            else -> if (!shownThisTurn) held.update { it.showing(card) }
        }
    }

    internal fun codesCleared(cleared: ClearedCard, owner: CardOwner) =
        held.update { it.ownedBy(owner).withoutCleared(cleared.gone).showing(cleared.card) }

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

    fun toolShowed(card: CallCard, owner: CardOwner) {
        shownThisTurn = true
        val placed = if (card is CallCard.WebPages) card.copy(linesAbove = linesNow()) else card
        held.update { it.ownedBy(owner).showing(placed) }
    }

    fun reportShown(card: CallCard.Report) {
        shownThisTurn = true
        held.update { it.showing(card) }
    }

    internal fun reportSettled(card: CallCard.Report) =
        held.update { deck -> if (card.copy(state = ReportState.Sending) in deck.cards) deck.showing(card) else deck }

    fun reportDropped() = held.update { it.withoutReport() }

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

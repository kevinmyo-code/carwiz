package app.otto.ios

import app.otto.voice.CallCard
import app.otto.voice.CardDeck
import app.otto.voice.FrameValue
import app.otto.model.LeakSpot
import app.otto.voice.GaugeReading
import app.otto.voice.GuidedTestLook
import app.otto.voice.LeakMap
import app.otto.voice.LeakSketch
import app.otto.voice.MisfireLook
import app.otto.voice.MisfireMap
import app.otto.voice.Sketch
import app.otto.voice.StepLook
import app.otto.voice.WebPage
import app.otto.voice.readAmount

class DeckView internal constructor(val cards: List<CardView>, val front: Int, val shows: Int) {
    internal constructor(deck: CardDeck) : this(deck.cards.map(::cardView), deck.front, deck.shows)
}

sealed class CardView

class CodeCardView internal constructor(val code: String, val meaning: String, val pendingOnly: Boolean) : CardView()

class GaugeCardView internal constructor(val name: String, val reading: GaugeView) : CardView()

class ServiceHistoryCardView internal constructor(val entries: List<ServiceEntryView>) : CardView()

class FreezeFrameCardView internal constructor(val code: String, val meaning: String?, val values: List<FrameValueView>) : CardView()

class GuidedTestCardView internal constructor(val code: String, val name: String, val steps: List<StepLook>, val result: List<String>) : CardView()

class LeakHuntCardView internal constructor(val engine: String, val sketch: Sketch, val caption: String, val spots: List<LeakSpot>, val sites: List<String>) : CardView()

class MisfireCardView internal constructor(val look: MisfireLook) : CardView()

class WebPagesCardView internal constructor(val pages: List<WebPage>) : CardView()

class AdapterCardView internal constructor(val name: String, val dollars: Int, val note: String, val listing: String) : CardView()

class FrameValueView internal constructor(val name: String, val amount: String?)

sealed class GaugeView

class GaugeReadView internal constructor(private val reading: GaugeReading.Read) : GaugeView() {
    val value: String get() = reading.value
    val unit: String get() = reading.unit
    val low: String get() = reading.low
    val high: String get() = reading.high

    fun lit(ticks: Int): Int = reading.lit(ticks)
}

object GaugeNotReadView : GaugeView()

object GaugeEndedView : GaugeView()

private fun cardView(card: CallCard): CardView = when (card) {
    is CallCard.TroubleCode -> CodeCardView(card.code, card.meaning, card.pendingOnly)
    is CallCard.Gauge -> GaugeCardView(card.name, gaugeView(card.reading))
    is CallCard.ServiceHistory -> ServiceHistoryCardView(card.entries.map { entryView(it, card.units) })
    is CallCard.FreezeFrame -> FreezeFrameCardView(card.frame.code, card.frame.meaning, card.frame.values.map(::frameValueView))
    is CallCard.GuidedTest -> GuidedTestLook.of(card.test).let { GuidedTestCardView(card.code, it.name, it.steps, it.result) }
    is CallCard.LeakHunt -> leakHuntView(card.map)
    is CallCard.Misfire -> misfireView(card.map)
    is CallCard.WebPages -> WebPagesCardView(card.pages)
    is CallCard.Adapter -> AdapterCardView(card.pick.name, card.pick.dollars, card.pick.note.replaceFirstChar { it.titlecase() }, card.pick.listing)
}

internal fun leakHuntView(map: LeakMap): LeakHuntCardView = LeakHuntCardView(map.title, LeakSketch.of(map), map.caption, map.spots, map.sites)

internal fun misfireView(map: MisfireMap): MisfireCardView = MisfireCardView(MisfireLook.of(map))

private fun frameValueView(value: FrameValue): FrameValueView = FrameValueView(value.name.replaceFirstChar { it.titlecase() }, value.readAmount)

private fun gaugeView(reading: GaugeReading): GaugeView = when (reading) {
    GaugeReading.NotRead -> GaugeNotReadView
    GaugeReading.CallEnded -> GaugeEndedView
    is GaugeReading.Read -> GaugeReadView(reading)
}

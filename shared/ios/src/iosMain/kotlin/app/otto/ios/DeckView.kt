package app.otto.ios

import app.otto.voice.CallCard
import app.otto.voice.CardDeck
import app.otto.voice.CardLine
import app.otto.voice.FeedbackType
import app.otto.voice.FrameValue
import app.otto.model.LeakSpot
import app.otto.voice.GaugeReading
import app.otto.voice.GuidedTestLook
import app.otto.voice.LeakMap
import app.otto.voice.LeakSketch
import app.otto.voice.MisfireLook
import app.otto.voice.MisfireMap
import app.otto.voice.OttoVoice
import app.otto.voice.ReportState
import app.otto.voice.Sketch
import app.otto.voice.StepLook
import app.otto.voice.WebPage
import app.otto.voice.readAmount

class DeckView internal constructor(val cards: List<CardView>, val front: Int, val shows: Int) {
    internal constructor(deck: CardDeck) : this(deck.cards.map { cardView(it, deck.voice) }, deck.front, deck.shows)
}

sealed class CardView

class CodeCardView internal constructor(val code: String, val meaning: String, val pendingOnly: Boolean) : CardView()

class GaugeCardView internal constructor(val name: String, val reading: GaugeView) : CardView()

class ServiceHistoryCardView internal constructor(val entries: List<ServiceEntryView>, val lit: Int) : CardView()

class UpcomingCardView internal constructor(val services: List<UpcomingServiceView>, val lit: Int) : CardView()

class UpcomingServiceView internal constructor(val item: String, val due: ServiceDueView?)

class FactsCardView internal constructor(val topic: String, val title: String, val lines: List<CardLineView>, val note: String?) : CardView()

sealed class CardLineView

class FactLineView internal constructor(val name: String, val value: String) : CardLineView()

class PointLineView internal constructor(val number: Int?, val title: String, val detail: String?) : CardLineView()

class FreezeFrameCardView internal constructor(val code: String, val meaning: String?, val values: List<FrameValueView>) : CardView()

class GuidedTestCardView internal constructor(val code: String, val name: String, val steps: List<StepLook>, val result: List<String>) : CardView()

class LeakHuntCardView internal constructor(val engine: String, val sketch: Sketch, val caption: String, val spots: List<LeakSpot>, val sites: List<String>) : CardView()

class MisfireCardView internal constructor(val look: MisfireLook) : CardView()

class WebPagesCardView internal constructor(val pages: List<WebPage>, val linesAbove: Int) : CardView()

class AdapterCardView internal constructor(val name: String, val dollars: Int, val note: String, val listing: String) : CardView()

class ReportCardView internal constructor(val type: FeedbackType, val summary: String, val state: ReportState) : CardView() {
    companion object {
        const val SEND_WORDS = CallCard.Report.SEND_WORDS
    }
}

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

private fun cardView(card: CallCard, voice: OttoVoice): CardView = when (card) {
    is CallCard.TroubleCode -> CodeCardView(card.code, card.meaning, card.pendingOnly)
    is CallCard.Gauge -> GaugeCardView(card.name, gaugeView(card.reading))
    is CallCard.ServiceHistory -> ServiceHistoryCardView(card.entries.map { entryView(it, card.units, voice = voice) }, card.lit)
    is CallCard.Upcoming -> UpcomingCardView(card.due.map { UpcomingServiceView(serviceKey(it.item, voice), dueView(it, card.units, voice)) }, card.lit)
    is CallCard.Facts -> FactsCardView(card.topic.name, card.title, card.lines.map(::lineView), card.note)
    is CallCard.FreezeFrame -> FreezeFrameCardView(card.frame.code, card.frame.meaning, card.frame.values.map(::frameValueView))
    is CallCard.GuidedTest -> GuidedTestLook.of(card.test).let { GuidedTestCardView(card.code, it.name, it.steps, it.result) }
    is CallCard.LeakHunt -> leakHuntView(card.map)
    is CallCard.Misfire -> misfireView(card.map)
    is CallCard.WebPages -> WebPagesCardView(card.pages, card.linesAbove)
    is CallCard.Adapter -> AdapterCardView(card.pick.name, card.pick.dollars, card.pick.note.replaceFirstChar { it.titlecase() }, card.pick.listing)
    is CallCard.Report -> ReportCardView(card.type, card.summary, card.state)
}

private fun lineView(line: CardLine): CardLineView = when (line) {
    is CardLine.Fact -> FactLineView(line.name, line.value)
    is CardLine.Point -> PointLineView(line.number, line.title, line.detail)
    is CardLine.Step -> PointLineView(line.number, line.text, detail = null)
}

internal fun leakHuntView(map: LeakMap): LeakHuntCardView = LeakHuntCardView(map.title, LeakSketch.of(map), map.caption, map.spots, map.sites)

internal fun misfireView(map: MisfireMap): MisfireCardView = MisfireCardView(MisfireLook.of(map))

private fun frameValueView(value: FrameValue): FrameValueView = FrameValueView(value.name.replaceFirstChar { it.titlecase() }, value.readAmount)

private fun gaugeView(reading: GaugeReading): GaugeView = when (reading) {
    GaugeReading.NotRead -> GaugeNotReadView
    GaugeReading.CallEnded -> GaugeEndedView
    is GaugeReading.Read -> GaugeReadView(reading)
}

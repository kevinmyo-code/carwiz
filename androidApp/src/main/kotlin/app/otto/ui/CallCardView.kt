package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.AdapterPick
import app.otto.voice.CallCard
import app.otto.voice.FrameValue
import app.otto.voice.GaugeReading
import app.otto.voice.OttoVoice
import app.otto.voice.StoredFrame
import app.otto.voice.readAmount

private val codeGlyph = 28.dp

@Composable
fun CallCardView(card: CallCard, modifier: Modifier = Modifier, voice: OttoVoice = OttoVoice.Standard, onSendReport: () -> Unit = {}) {
    when (card) {
        is CallCard.TroubleCode -> TroubleCodeCard(card, modifier)
        is CallCard.Gauge -> GaugeCard(card, modifier)
        is CallCard.ServiceHistory -> LogbookCard(card, voice, modifier)
        is CallCard.Upcoming -> UpcomingCard(card, voice, modifier)
        is CallCard.Facts -> FactsCard(card, modifier)
        is CallCard.FreezeFrame -> FreezeFrameCard(card.frame, modifier)
        is CallCard.GuidedTest -> GuidedTestCard(card, modifier)
        is CallCard.LeakHunt -> LeakHuntCard(card, modifier)
        is CallCard.Misfire -> MisfireCard(card, modifier)
        is CallCard.WebPages -> WebPagesCard(card, modifier)
        is CallCard.Adapter -> AdapterCard(card.pick, modifier)
        is CallCard.Report -> ReportCard(card, onSendReport, modifier)
    }
}

@Composable
internal fun CardFrame(label: String, source: String, modifier: Modifier, content: @Composable () -> Unit) {
    Block(modifier, head = label, note = source) { content() }
}

@Composable
private fun TroubleCodeCard(card: CallCard.TroubleCode, modifier: Modifier) {
    CardFrame(stringResource(R.string.card_code_label), stringResource(R.string.card_from_the_car), modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.near), verticalAlignment = Alignment.CenterVertically) {
            Icon(OttoIcons.Engine, contentDescription = null, tint = if (card.pendingOnly) OttoTheme.colors.ink else OttoTheme.colors.fault, modifier = Modifier.size(codeGlyph))
            Text(card.code, style = OttoTheme.type.code.copy(fontSize = 40.sp, lineHeight = 44.sp), color = OttoTheme.colors.ink)
        }
        Text(card.meaning, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
    }
}

@Composable
private fun GaugeCard(card: CallCard.Gauge, modifier: Modifier) {
    val reading = card.reading
    val source = if (reading == GaugeReading.CallEnded) R.string.card_from_the_car else R.string.card_each_second
    CardFrame(stringResource(R.string.card_live_label), stringResource(source), modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Text(card.name.replaceFirstChar { it.titlecase() }, style = OttoTheme.type.label, color = OttoTheme.colors.muted, modifier = Modifier.weight(1f))
            when (reading) {
                GaugeReading.NotRead -> Text(stringResource(R.string.card_not_read), style = OttoTheme.type.heading, color = OttoTheme.colors.muted)
                GaugeReading.CallEnded -> Text(stringResource(R.string.call_ended), style = OttoTheme.type.heading, color = OttoTheme.colors.muted)
                is GaugeReading.Read -> Figure(reading)
            }
        }
        if (reading is GaugeReading.Read) {
            SegmentBar(SegmentRow.LiveGauge, litSegments(reading.lit(SegmentRow.LiveGauge.count), SegmentRow.LiveGauge.count))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.card_low, "${reading.low} ${reading.unit}"), style = OttoTheme.type.small, color = OttoTheme.colors.muted)
                Text(stringResource(R.string.card_high, "${reading.high} ${reading.unit}"), style = OttoTheme.type.small, color = OttoTheme.colors.muted)
            }
        }
    }
}

@Composable
private fun LogbookCard(card: CallCard.ServiceHistory, voice: OttoVoice, modifier: Modifier) {
    CardFrame(stringResource(R.string.logbook), stringResource(R.string.card_from_your_log), modifier) {
        if (card.entries.isEmpty()) BlockLine(stringResource(R.string.card_service_empty))
        LitFirst(card.entries, card.lit) { entry -> LogRow(doneText(entry.done), workText(entry.work, voice), entry.mileage, card.units) }
    }
}

@Composable
private fun UpcomingCard(card: CallCard.Upcoming, voice: OttoVoice, modifier: Modifier) {
    CardFrame(stringResource(R.string.maintenance_upcoming), stringResource(R.string.card_from_your_log), modifier) {
        LitFirst(card.due, card.lit) { due -> ServiceDueRow(due, card.units, voice) }
    }
}

@Composable
private fun <T> LitFirst(items: List<T>, lit: Int, row: @Composable (T) -> Unit) {
    if (lit > 0) {
        Column(Modifier.background(OttoTheme.colors.sunk, OttoTheme.shapes.card).padding(horizontal = OttoSpace.row)) { Ruled(items.take(lit), rule = OttoTheme.colors.card, row = row) }
    }
    if (items.size > lit) Column { Ruled(items.drop(lit), row = row) }
}

@Composable
private fun FreezeFrameCard(frame: StoredFrame.Frame, modifier: Modifier) {
    CardFrame(stringResource(R.string.card_frame_label), stringResource(R.string.card_from_the_car), modifier) {
        Text(frame.code, style = OttoTheme.type.code, color = OttoTheme.colors.ink)
        frame.meaning?.let { Text(it, style = OttoTheme.type.heading, color = OttoTheme.colors.ink) }
        Column {
            Ruled(frame.values) { value -> FrameRow(value) }
        }
    }
}

@Composable
fun WebPagesCard(card: CallCard.WebPages, modifier: Modifier = Modifier) {
    val links = LocalUriHandler.current
    CardFrame(stringResource(R.string.card_pages_label), stringResource(R.string.card_from_the_web), modifier) {
        Column {
            Ruled(card.pages) { page -> OpenRow(page.title, page.site, onOpen = { links.openUri(page.url) }) }
        }
    }
}

@Composable
private fun AdapterCard(pick: AdapterPick, modifier: Modifier) {
    val links = LocalUriHandler.current
    CardFrame(stringResource(R.string.card_adapter_label), stringResource(R.string.card_works_with_otto), modifier) {
        Text(pick.name, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        Text(stringResource(R.string.card_adapter_price, pick.dollars), style = OttoTheme.type.subtitle, color = OttoTheme.colors.ink)
        Text(pick.note.replaceFirstChar { it.titlecase() }, style = OttoTheme.type.body, color = OttoTheme.colors.muted)
        SecondButton(stringResource(R.string.card_view_on_amazon), { links.openUri(pick.listing) }, Modifier.fillMaxWidth())
    }
}

@Composable
private fun FrameRow(value: FrameValue) {
    BlockRow(horizontalArrangement = Arrangement.SpaceBetween) {
        Text(value.name.replaceFirstChar { it.titlecase() }, style = OttoTheme.type.body, color = OttoTheme.colors.ink, modifier = Modifier.weight(1f))
        when (val amount = value.readAmount) {
            null -> Text(stringResource(R.string.card_not_read), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            else -> Text(amount, style = OttoTheme.type.code, color = OttoTheme.colors.ink)
        }
    }
}

@Composable
private fun Figure(reading: GaugeReading.Read) {
    Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.tight), verticalAlignment = Alignment.Bottom) {
        Text(reading.value, style = OttoTheme.type.figure, color = OttoTheme.colors.ink)
        Text(reading.unit, style = OttoTheme.type.subtitle, color = OttoTheme.colors.muted)
    }
}

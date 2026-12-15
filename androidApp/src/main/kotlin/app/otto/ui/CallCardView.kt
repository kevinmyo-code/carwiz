package app.otto.ui

import androidx.compose.foundation.border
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard
import app.otto.voice.GaugeReading
import kotlin.math.roundToInt

private val codeGlyph = 28.dp

@Composable
fun CallCardView(card: CallCard, modifier: Modifier = Modifier) {
    when (card) {
        is CallCard.TroubleCode -> TroubleCodeCard(card, modifier)
        is CallCard.Gauge -> GaugeCard(card, modifier)
    }
}

@Composable
private fun CardFrame(label: String, source: String, modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().border(OttoStroke.control, OttoTheme.colors.line, OttoTheme.shapes.tag).padding(OttoSpace.row),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label.uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
            Text(source, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
        }
        content()
    }
}

@Composable
private fun TroubleCodeCard(card: CallCard.TroubleCode, modifier: Modifier) {
    CardFrame(stringResource(R.string.card_code_label), stringResource(R.string.card_from_the_car), modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.near), verticalAlignment = Alignment.CenterVertically) {
            Icon(OttoIcons.Engine, contentDescription = null, tint = OttoTheme.colors.fault, modifier = Modifier.size(codeGlyph))
            Text(card.code.uppercase(), style = OttoTheme.type.code.copy(fontSize = 28.sp, lineHeight = 32.sp), color = OttoTheme.colors.ink)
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
            Text(card.name.uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted, modifier = Modifier.weight(1f))
            when (reading) {
                GaugeReading.NotRead -> Text(stringResource(R.string.card_not_read), style = OttoTheme.type.heading, color = OttoTheme.colors.muted)
                GaugeReading.CallEnded -> Text(stringResource(R.string.call_ended), style = OttoTheme.type.heading, color = OttoTheme.colors.muted)
                is GaugeReading.Read -> Figure(reading)
            }
        }
        if (reading is GaugeReading.Read) {
            TickBar(TickRow.Checklist, lights(reading.fill))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.card_low, "${reading.low} ${reading.unit}"), style = OttoTheme.type.small, color = OttoTheme.colors.muted)
                Text(stringResource(R.string.card_high, "${reading.high} ${reading.unit}"), style = OttoTheme.type.small, color = OttoTheme.colors.muted)
            }
        }
    }
}

@Composable
private fun Figure(reading: GaugeReading.Read) {
    Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.tight), verticalAlignment = Alignment.Bottom) {
        Text(reading.value, style = OttoTheme.type.figure, color = OttoTheme.colors.ink)
        Text(reading.unit, style = OttoTheme.type.figure.copy(fontSize = 20.sp, lineHeight = 24.sp), color = OttoTheme.colors.muted)
    }
}

private fun lights(fill: Double): List<TickLight> {
    val lit = (fill.coerceIn(0.0, 1.0) * TickRow.Checklist.count).roundToInt()
    return List(TickRow.Checklist.count) { if (it < lit) TickLight.Lit else TickLight.Unlit }
}

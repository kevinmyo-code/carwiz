package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import app.otto.R
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard
import app.otto.voice.CardLine
import app.otto.voice.FactTopic

@Composable
internal fun FactsCard(card: CallCard.Facts, modifier: Modifier) {
    CardFrame(stringResource(factsLabel(card.topic)), stringResource(factsSource(card.topic)), modifier) {
        Text(card.title, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        if (card.lines.isNotEmpty()) Column { card.lines.forEach { FactsLine(it) } }
        card.note?.let { Muted(it) }
    }
}

@Composable
private fun FactsLine(line: CardLine) = when (line) {
    is CardLine.Fact -> FactRow(line.name, line.value)
    is CardLine.Point -> {
        Rule()
        NumberedRow(line.number, line.title, line.detail)
    }
    is CardLine.Step -> {
        Rule()
        NumberedRow(line.number, line.text, detail = null)
    }
}

@StringRes
internal fun factsLabel(topic: FactTopic): Int = when (topic) {
    FactTopic.Car -> R.string.card_car_label
    FactTopic.CarFound -> R.string.card_car_found_label
    FactTopic.OpenProblem -> R.string.card_problem_label
    FactTopic.CodesCleared -> R.string.card_cleared_label
    FactTopic.Causes -> R.string.card_causes_label
    FactTopic.RepairGuide -> R.string.card_guide_label
    FactTopic.FluidLeak -> R.string.card_fluid_label
    FactTopic.Recalls -> R.string.card_recalls_label
    FactTopic.MonitorTests -> R.string.card_monitors_label
    FactTopic.ObdPort -> R.string.card_port_label
    FactTopic.PastDrives -> R.string.card_drives_label
}

@StringRes
private fun factsSource(topic: FactTopic): Int = when (topic) {
    FactTopic.Car -> R.string.card_from_your_garage
    FactTopic.CarFound, FactTopic.CodesCleared, FactTopic.MonitorTests -> R.string.card_from_the_car
    FactTopic.OpenProblem -> R.string.card_from_past_calls
    FactTopic.Causes, FactTopic.RepairGuide, FactTopic.FluidLeak, FactTopic.ObdPort -> R.string.card_from_guides
    FactTopic.Recalls -> R.string.card_from_nhtsa
    FactTopic.PastDrives -> R.string.card_from_your_drives
}

@Composable
internal fun factsGlyph(topic: FactTopic): ImageVector = when (topic) {
    FactTopic.Car, FactTopic.CarFound -> OttoIcons.Car
    FactTopic.OpenProblem, FactTopic.PastDrives -> OttoIcons.PastCalls
    FactTopic.CodesCleared, FactTopic.RepairGuide, FactTopic.MonitorTests -> OttoIcons.Check
    FactTopic.Causes, FactTopic.FluidLeak, FactTopic.Recalls -> OttoIcons.Engine
    FactTopic.ObdPort -> OttoIcons.Link
}

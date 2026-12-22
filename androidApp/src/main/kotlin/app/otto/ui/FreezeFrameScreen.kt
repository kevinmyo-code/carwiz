package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.cartools.FrameLookup
import app.otto.cartools.FrameRow
import app.otto.cartools.FrameSheet
import app.otto.cartools.FrameVerdict
import app.otto.cartools.frameFor
import app.otto.garage.DriveTrend
import app.otto.garage.FrameCondition
import app.otto.garage.SavedCar
import app.otto.garage.activeCodes
import app.otto.model.Units
import app.otto.obd.CodeKind
import app.otto.obd.DtcCode
import app.otto.obd.LivePid
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.readFigure

@Composable
fun FreezeFrameRoute(car: SavedCar, code: DtcCode, units: Units, trendOf: suspend (LivePid) -> DriveTrend?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val lookup = remember(car, code, units) { car.frameFor(code, units) }
    val reading = (lookup as? FrameLookup.Saved)?.sheet?.trendReading
    val trend by produceState<DriveTrend?>(null, car, code, reading) { value = reading?.let { trendOf(it) } }
    FreezeFrameScreen(code, car.details.make, car.activeKinds(code), lookup, trend, onBack, modifier)
}

@Composable
fun FreezeFrameScreen(code: DtcCode, make: String?, kinds: Set<CodeKind>, lookup: FrameLookup, trend: DriveTrend?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val sheet = (lookup as? FrameLookup.Saved)?.sheet
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.freeze_frame_title), line = stringResource(R.string.freeze_frame_line))
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            item { CodeHero(code, make, kinds, sheet) }
            item {
                when (lookup) {
                    is FrameLookup.Saved -> MomentBlock(lookup.sheet)
                    FrameLookup.NoneForCode -> NoFrame(R.string.freeze_frame_none)
                    FrameLookup.NotRead -> NoFrame(R.string.freeze_frame_not_read)
                }
            }
            trend?.let { item { FrameTrendBlock(it) } }
        }
    }
}

@Composable
private fun CodeHero(code: DtcCode, make: String?, kinds: Set<CodeKind>, sheet: FrameSheet?) {
    val colors = OttoTheme.colors
    val loud = kinds.any { chipTone(it) == ChipTone.Alert }
    val ink = if (loud) colors.onAlert else colors.ink
    Column(
        Modifier.fillMaxWidth().background(if (loud) colors.alert else colors.card, OttoTheme.shapes.card).padding(OttoSpace.block),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.tight),
    ) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Text(code.value, style = OttoTheme.type.code.copy(fontSize = 40.sp, lineHeight = 44.sp), color = ink)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(OttoSpace.tight), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
                kinds.sortedBy { it.ordinal }.forEach { kind ->
                    val tone = chipTone(kind)
                    Chip(stringResource(kindTag(kind)), if (tone == ChipTone.Alert) ChipTone.OnAlert else tone)
                }
            }
        }
        Text(codeMeaning(code, make), style = OttoTheme.type.strong, color = ink)
        sheet?.let { Text(stringResource(it.condition.words.read, dayAndTimeText(it.readAt)), style = OttoTheme.type.body, color = ink) }
    }
}

@Composable
private fun MomentBlock(sheet: FrameSheet) {
    ListBlock(head = stringResource(R.string.freeze_frame_moment)) {
        if (sheet.rows.any { it.bar?.normal != null }) Muted(stringResource(sheet.condition.words.normal), Modifier.padding(bottom = OttoSpace.tight))
        Ruled(sheet.rows) { FrameValueRow(it) }
    }
}

@Composable
private fun FrameValueRow(row: FrameRow) {
    val colors = OttoTheme.colors
    val verdict = row.bar?.normal?.verdict?.let(::verdictWord)
    Column(
        Modifier.fillMaxWidth().padding(vertical = OttoSpace.row).semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(row.value.name.replaceFirstChar { it.titlecase() }, Modifier.weight(1f, fill = false), style = OttoTheme.type.heading, color = colors.ink)
                verdict?.let { Text(stringResource(it), Modifier.padding(start = OttoSpace.near), style = OttoTheme.type.label, color = colors.fault) }
            }
            when (val figure = row.value.readFigure) {
                null -> Text(stringResource(R.string.card_not_read), style = OttoTheme.type.label, color = colors.muted)
                else -> Row(Modifier.padding(start = OttoSpace.near), horizontalArrangement = Arrangement.spacedBy(OttoSpace.tight), verticalAlignment = Alignment.Bottom) {
                    Text(figure, style = OttoTheme.type.subtitle, color = if (verdict == null) colors.ink else colors.fault)
                    Text(row.value.unit, style = OttoTheme.type.small, color = colors.muted)
                }
            }
        }
        row.bar?.let { NormalBar(it) }
    }
}

@Composable
private fun NoFrame(@StringRes line: Int) {
    Block { Text(stringResource(line), style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
}

@StringRes
private fun verdictWord(verdict: FrameVerdict): Int? = when (verdict) {
    FrameVerdict.High -> R.string.freeze_frame_high
    FrameVerdict.Low -> R.string.freeze_frame_low
    FrameVerdict.InRange -> null
}

private class ConditionWords(@StringRes val read: Int, @StringRes val normal: Int)

private val FrameCondition.words: ConditionWords
    get() = when (this) {
        FrameCondition.Idle -> ConditionWords(R.string.freeze_frame_read_idle, R.string.freeze_frame_normal_idle)
        FrameCondition.Driving -> ConditionWords(R.string.freeze_frame_read_driving, R.string.freeze_frame_normal_driving)
        FrameCondition.Unknown -> ConditionWords(R.string.freeze_frame_read_unknown, R.string.freeze_frame_normal_unknown)
    }

private fun SavedCar.activeKinds(code: DtcCode): Set<CodeKind> =
    scans.lastOrNull()?.reads?.activeCodes()?.firstOrNull { it.code == code }?.kinds.orEmpty()

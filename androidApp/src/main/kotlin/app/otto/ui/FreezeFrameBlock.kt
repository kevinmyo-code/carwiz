package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.cartools.FrameLookup
import app.otto.cartools.FrameRow
import app.otto.cartools.FrameSheet
import app.otto.cartools.FrameVerdict
import app.otto.garage.FrameCondition
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.readFigure

@Composable
fun FreezeFrameBlock(lookup: FrameLookup) = when (lookup) {
    is FrameLookup.Saved -> MomentBlock(lookup.sheet)
    FrameLookup.NoneForCode -> NoFrame(R.string.freeze_frame_none)
    FrameLookup.NotRead -> NoFrame(R.string.freeze_frame_not_read)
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
    Block(head = stringResource(R.string.code_when_set)) { Text(stringResource(line), style = OttoTheme.type.body, color = OttoTheme.colors.ink) }
}

@StringRes
private fun verdictWord(verdict: FrameVerdict): Int? = when (verdict) {
    FrameVerdict.High -> R.string.freeze_frame_high
    FrameVerdict.Low -> R.string.freeze_frame_low
    FrameVerdict.InRange -> null
}

class ConditionWords(@StringRes val read: Int, @StringRes val normal: Int)

val FrameCondition.words: ConditionWords
    get() = when (this) {
        FrameCondition.Idle -> ConditionWords(R.string.freeze_frame_read_idle, R.string.freeze_frame_normal_idle)
        FrameCondition.Driving -> ConditionWords(R.string.freeze_frame_read_driving, R.string.freeze_frame_normal_driving)
        FrameCondition.Unknown -> ConditionWords(R.string.freeze_frame_read_unknown, R.string.freeze_frame_normal_unknown)
    }

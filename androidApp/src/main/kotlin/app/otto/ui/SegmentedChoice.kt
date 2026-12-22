package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme

private val SMALLEST_PART_TEXT = 13.sp

@Composable
fun <T> SegmentedChoice(
    parts: List<T>,
    picked: T?,
    word: @Composable (T) -> String,
    onPick: (T?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val part: @Composable (T, Modifier) -> Unit = { it, space -> SegmentPart(word(it), on = it == picked, onClick = { onPick(if (it == picked) null else it) }, space) }
    val group = modifier.fillMaxWidth()
    if (pairsFit()) {
        Row(
            group.height(OttoSize.segmented).background(OttoTheme.colors.sunk, OttoTheme.shapes.button).padding(OttoSize.segmentedInset).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(OttoSize.segmentedInset),
        ) {
            parts.forEach { part(it, Modifier.weight(1f).fillMaxHeight()) }
        }
    } else {
        Column(group.background(OttoTheme.colors.sunk, OttoTheme.shapes.card).padding(OttoSize.segmentedInset).selectableGroup()) {
            parts.forEach { part(it, Modifier.fillMaxWidth().heightIn(min = OttoSize.touch)) }
        }
    }
}

@Composable
private fun SegmentPart(text: String, on: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = OttoTheme.colors
    Box(
        modifier
            .clip(OttoTheme.shapes.button)
            .background(if (on) colors.ink else Color.Transparent)
            .selectable(selected = on, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        FittedLine(
            text,
            OttoTheme.type.button.copy(color = if (on) colors.onInk else colors.ink),
            smallest = SMALLEST_PART_TEXT,
            Modifier.padding(horizontal = OttoSize.segmentedInset),
        )
    }
}

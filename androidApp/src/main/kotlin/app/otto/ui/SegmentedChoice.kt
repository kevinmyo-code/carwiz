package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
    Row(
        modifier
            .fillMaxWidth()
            .height(OttoSize.segmented)
            .background(OttoTheme.colors.sunk, OttoTheme.shapes.button)
            .padding(OttoSize.segmentedInset)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(OttoSize.segmentedInset),
    ) {
        parts.forEach { part ->
            val on = part == picked
            SegmentPart(word(part), on, onClick = { onPick(if (on) null else part) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun SegmentPart(text: String, on: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = OttoTheme.colors
    Box(
        modifier
            .fillMaxHeight()
            .clip(OttoTheme.shapes.button)
            .background(if (on) colors.ink else Color.Transparent)
            .selectable(selected = on, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text,
            modifier = Modifier.padding(horizontal = OttoSize.segmentedInset),
            style = OttoTheme.type.button.copy(color = if (on) colors.onInk else colors.ink),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = SMALLEST_PART_TEXT, maxFontSize = OttoTheme.type.button.fontSize),
        )
    }
}

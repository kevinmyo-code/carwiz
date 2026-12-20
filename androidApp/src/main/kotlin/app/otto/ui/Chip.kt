package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme

enum class ChipTone { Neutral, Alert, OnAlert, Overdue, Selected }

@Composable
fun Chip(text: String, tone: ChipTone, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    val (fill, ink) = when (tone) {
        ChipTone.Neutral -> colors.sunk to colors.ink
        ChipTone.Alert -> colors.alert to colors.onAlert
        ChipTone.OnAlert -> colors.onAlert to colors.alert
        ChipTone.Overdue -> colors.warning to colors.onWarning
        ChipTone.Selected -> colors.ink to colors.onInk
    }
    Text(
        text,
        modifier = modifier
            .heightIn(min = OttoSize.tag)
            .background(fill, OttoTheme.shapes.tag)
            .padding(horizontal = OttoSize.tagPadding)
            .wrapContentHeight(),
        style = OttoTheme.type.label,
        color = ink,
        maxLines = 1,
    )
}

package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Transparent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.toColorInt
import app.otto.R
import app.otto.garage.model3d.CarPaint
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun CarPaintSheet(picked: CarPaint?, onPick: (CarPaint) -> Unit, onDismiss: () -> Unit) {
    Sheet(
        title = stringResource(R.string.car_3d_paint),
        onDismiss = onDismiss,
        buttons = { SecondButton(stringResource(R.string.done), onDismiss, Modifier.weight(1f)) },
    ) {
        FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(OttoSpace.near), verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
            CarPaint.entries.forEach { paint -> Swatch(paint, selected = paint == picked, onPick = { onPick(paint) }) }
        }
        picked?.let { Muted(stringResource(it.label)) }
    }
}

@Composable
private fun Swatch(paint: CarPaint, selected: Boolean, onPick: () -> Unit) {
    val name = stringResource(paint.label)
    PaintDot(
        paint,
        Modifier
            .size(OttoSize.touch)
            .clip(CircleShape)
            .selectable(selected, role = Role.RadioButton, onClick = onPick)
            .semantics { contentDescription = name }
            .border(OttoStroke.selectedRing, if (selected) OttoTheme.colors.ink else Transparent, CircleShape),
    )
}

@Composable
fun PaintKey(paint: CarPaint, onOpen: () -> Unit) {
    val name = stringResource(R.string.car_3d_paint)
    PaintDot(paint, Modifier.size(OttoSize.touch).clip(CircleShape).clickable(role = Role.Button, onClick = onOpen).semantics { contentDescription = name })
}

@Composable
private fun PaintDot(paint: CarPaint, modifier: Modifier) = Box(
    modifier
        .padding(OttoSpace.tight + OttoStroke.selectedRing)
        .background(Color(paint.hex.toColorInt()), CircleShape)
        .border(OttoStroke.rule, OttoTheme.colors.muted, CircleShape),
)

private val CarPaint.label: Int
    @StringRes get() = when (this) {
        CarPaint.Black -> R.string.car_3d_paint_black
        CarPaint.White -> R.string.car_3d_paint_white
        CarPaint.Silver -> R.string.car_3d_paint_silver
        CarPaint.DeepRed -> R.string.car_3d_paint_deep_red
        CarPaint.DarkBlue -> R.string.car_3d_paint_dark_blue
        CarPaint.ForestGreen -> R.string.car_3d_paint_forest_green
        CarPaint.Orange -> R.string.car_3d_paint_orange
    }

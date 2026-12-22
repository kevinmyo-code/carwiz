package app.otto.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

private val buttonPadding = PaddingValues(horizontal = OttoSize.buttonPadding)
private val quietPadding = PaddingValues(horizontal = OttoSpace.row, vertical = OttoSpace.near)

val LocalButtonHeight = staticCompositionLocalOf { OttoSize.button }

@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = OttoTheme.colors
    PillButton(text, onClick, modifier, enabled, fill = colors.ink, ink = colors.onInk)
}

@Composable
fun ScanButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = OttoTheme.colors
    PillButton(text, onClick, modifier, enabled, fill = colors.scan, ink = colors.onScan)
}

@Composable
fun SecondButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, leading: (@Composable () -> Unit)? = null) {
    val colors = OttoTheme.colors
    val fill = if (LocalSurface.current == Surface.Block) colors.sunk else colors.card
    PillButton(text, onClick, modifier, enabled, fill = fill, ink = colors.ink, leading = leading)
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier, enabled: Boolean, fill: Color, ink: Color, leading: (@Composable () -> Unit)? = null) {
    val colors = OttoTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = LocalButtonHeight.current),
        shape = OttoTheme.shapes.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = fill,
            contentColor = ink,
            disabledContainerColor = colors.sunk,
            disabledContentColor = colors.line,
        ),
        elevation = null,
        contentPadding = buttonPadding,
    ) {
        leading?.let {
            it()
            Spacer(Modifier.width(OttoSpace.near))
        }
        Text(text, style = OttoTheme.type.button, textAlign = TextAlign.Center)
    }
}

fun Modifier.wordsAtStart(): Modifier = offset(x = -OttoSpace.row)

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = OttoTheme.colors
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = OttoSize.touch),
        enabled = enabled,
        shape = OttoTheme.shapes.button,
        colors = ButtonDefaults.textButtonColors(contentColor = colors.ink, disabledContentColor = colors.line),
        contentPadding = quietPadding,
    ) {
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        Text(
            text,
            modifier = Modifier.drawBehind {
                val shown = layout ?: return@drawBehind
                val y = shown.lastBaseline + OttoSize.underline.toPx()
                drawLine(if (enabled) colors.ink else colors.line, Offset(0f, y), Offset(size.width, y), OttoStroke.control.toPx())
            },
            style = OttoTheme.type.button,
            onTextLayout = { layout = it },
        )
    }
}

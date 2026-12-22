package app.otto.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp

private val PAIR_NEEDS = 280.dp

@Composable
fun pairsFit(needs: Dp = PAIR_NEEDS): Boolean {
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { width.toDp() / fontScale >= needs }
}

@Composable
fun tilesInARow(): Int = if (pairsFit()) 2 else 1

@Composable
fun FittedLine(text: String, style: TextStyle, smallest: TextUnit, modifier: Modifier = Modifier) {
    BasicText(text, modifier, style = style, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = smallest, maxFontSize = style.fontSize))
}

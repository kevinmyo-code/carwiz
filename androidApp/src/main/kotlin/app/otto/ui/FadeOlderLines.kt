package app.otto.ui

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

private val fadeHeight = 24.dp

fun Modifier.fadeOlderLines(list: LazyListState): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        if (list.canScrollBackward) drawRect(Brush.verticalGradient(0f to Color.Transparent, fadeHeight.toPx() / size.height to Color.Black), blendMode = BlendMode.DstIn)
    }

package app.otto.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline

fun Modifier.drawnFill(shape: Shape, color: () -> Color): Modifier = drawBehind { drawOutline(shape.createOutline(size, layoutDirection, this), color()) }

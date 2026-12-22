package app.otto.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath

class DialFace(private val outline: Path, private val side: Float) {
    fun DrawScope.drawDial(place: Rect, color: Color, turn: Float = 0f, alpha: Float = 1f) {
        withTransform({
            translate(place.left, place.top)
            scale(place.width / side, place.height / side, Offset.Zero)
            rotate(turn, Offset(side / 2, side / 2))
        }) { drawPath(outline, color, alpha) }
    }
}

@Composable
fun rememberDialFace(): DialFace {
    val dial = OttoIcons.Dial
    return remember(dial) { DialFace(dial.onlyPath().toEvenOdd(), dial.viewportWidth) }
}

@Composable
fun DialMark(color: Color, modifier: Modifier = Modifier, drawn: () -> Boolean = { true }, turn: () -> Float = { 0f }) {
    val face = rememberDialFace()
    Spacer(modifier.drawBehind { if (drawn()) with(face) { drawDial(Rect(Offset.Zero, size), color, turn()) } })
}

fun ImageVector.onlyPath(): List<PathNode> = root.filterIsInstance<VectorPath>().single().pathData

fun List<PathNode>.toEvenOdd(): Path = toPath().apply { fillType = PathFillType.EvenOdd }

package app.otto.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

object OttoIcons {
    val Back = outline("M15 18l-6-6 6-6")
    val Check = outline("M20 6 9 17l-5-5", width = 2.5f)
    val Settings = outline("M4 7h8M18 7h2M4 17h2M12 17h8", "M12 4h4v6h-4zM6 14h4v6H6z")
}

private fun outline(vararg paths: String, width: Float = 2f): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        paths.forEach {
            addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Square,
                strokeLineJoin = StrokeJoin.Miter,
            )
        }
    }.build()

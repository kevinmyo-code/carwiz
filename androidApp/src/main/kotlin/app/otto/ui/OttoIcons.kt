package app.otto.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

object OttoIcons {
    val Back = outline("M15 18l-6-6 6-6")
    val ChevronRight = outline("M9 18l6-6-6-6")
    val ChevronDown = outline("M6 9l6 6 6-6")
    val Check = outline("M20 6 9 17l-5-5", width = 2.5f)
    val PastCalls = outline("M4 6h16M4 12h16M4 18h10")
    val Settings = outline("M4 7h8M18 7h2M4 17h2M12 17h8", "M12 4h4v6h-4zM6 14h4v6H6z")
    val Engine = outline("M5 10h3l2-2h5l2 3h2v-1h2v7h-2v-1h-2v2H9l-2-2H5z", "M10 5h5M12.5 5v3M5 13H2.5M2.5 11v4")
    val Phone = phone(turn = 0f)
    val HangUp = phone(turn = 135f)
    val Speaker = outline("M11 5 6 9H2v6h4l5 4V5z", "M15.5 8.5a5 5 0 0 1 0 7", "M19 5a10 10 0 0 1 0 14")
    val Earpiece = outline("M6 8.5a6 6 0 1 1 12 0c0 3.5-3 4.5-3 7a3.5 3.5 0 0 1-7 0", "M9.5 9a2.5 2.5 0 0 1 5 0")
    val Chat = outline("M4 4h16v12H9l-5 4z")
    val Camera = outline("M2 7h5l2-3h6l2 3h5v13H2z", "M8 13a4 4 0 1 0 8 0a4 4 0 1 0-8 0")
    val Home = outline("M3 11 12 3l9 8v10h-6v-6H9v6H3z")
    val Send = outline("M12 20V5M5 12l7-7 7 7")
    val Delete = outline("M4 7h16M10 7V4h4v3M6 7l1 13h10l1-13M10 11v5M14 11v5")
}

private const val PHONE = "M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2"

private fun phone(turn: Float): ImageVector = icon {
    group(rotate = turn, pivotX = 12f, pivotY = 12f) {
        stroked(PHONE, 2f, StrokeCap.Butt, StrokeJoin.Round)
    }
}

private fun outline(vararg paths: String, width: Float = 2f): ImageVector = icon {
    paths.forEach { stroked(it, width, StrokeCap.Square, StrokeJoin.Miter) }
}

private fun icon(draw: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply(draw).build()

private fun ImageVector.Builder.stroked(path: String, width: Float, cap: StrokeCap, join: StrokeJoin) {
    addPath(
        pathData = addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = cap,
        strokeLineJoin = join,
    )
}

package app.otto.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.util.lerp
import app.otto.theme.OttoMotion

private const val UNLIT = 0.2f
private const val REST_FROM = 0.75f

private class ArcLights(private val from: Float, private val until: Float) {
    fun at(pass: Float): Float = when {
        pass < from -> UNLIT
        pass < until -> eased((pass - from) / (until - from), UNLIT, 1f)
        pass < REST_FROM -> 1f
        else -> eased((pass - REST_FROM) / (1f - REST_FROM), 1f, UNLIT)
    }

    private fun eased(share: Float, start: Float, end: Float) = lerp(start, end, OttoMotion.arcLights.transform(share))
}

private val innerLights = ArcLights(from = 0.1f, until = 0.3f)
private val outerLights = ArcLights(from = 0.3f, until = 0.5f)

class LinkMark(private val adapter: Path, private val innerArc: Path, private val outerArc: Path, private val side: Float) {
    fun DrawScope.drawLink(color: Color, signal: AdapterSignal) = scale(size.width / side, size.height / side, Offset.Zero) {
        drawPath(adapter, color)
        drawPath(innerArc, color, signal.inner)
        drawPath(outerArc, color, signal.outer)
    }
}

class AdapterSignal(private val pass: Animatable<Float, *>, private val searching: State<Float>) {
    val inner get() = lerp(1f, innerLights.at(pass.value), searching.value)
    val outer get() = lerp(1f, outerLights.at(pass.value), searching.value)
}

@Composable
fun rememberAdapterSignal(searches: Boolean): AdapterSignal {
    val pass = remember { Animatable(0f) }
    val searching = animateFloatAsState(if (searches) 1f else 0f, OttoMotion.arrive.spec(), label = "searching")
    LaunchedEffect(searches) {
        if (!searches) return@LaunchedEffect
        pass.snapTo(0f)
        pass.animateTo(1f, infiniteRepeatable(OttoMotion.arcsPass.spec()))
    }
    return remember(pass, searching) { AdapterSignal(pass, searching) }
}

@Composable
fun rememberLinkMark(): LinkMark {
    val link = OttoIcons.Link
    return remember(link) { link.split() }
}

private fun ImageVector.split(): LinkMark {
    val shapes = root.filterIsInstance<VectorPath>().single().pathData.shapes()
    val (inner, outer) = shapes.takeLast(2)
    return LinkMark(shapes.dropLast(2).flatten().toEvenOdd(), inner.toEvenOdd(), outer.toEvenOdd(), viewportWidth)
}

private fun List<PathNode>.shapes(): List<List<PathNode>> = fold(emptyList()) { shapes, node ->
    if (node is PathNode.MoveTo) shapes + listOf(listOf(node)) else shapes.dropLast(1) + listOf(shapes.last() + node)
}

private fun List<PathNode>.toEvenOdd(): Path = toPath().apply { fillType = PathFillType.EvenOdd }

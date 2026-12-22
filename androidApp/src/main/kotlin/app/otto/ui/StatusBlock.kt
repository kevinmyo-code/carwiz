package app.otto.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoMotion
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

enum class StatusTone { Alert, Plain }

enum class IconPlace { Above, Beside }

@Immutable
data class Stat(val label: String, val value: String)

private const val MOST_STATS = 3
private val wordGap = 10.dp
private val statsGap = 18.dp
private val statInset = 14.dp
private val statRoom = 24.dp

@Composable
fun StatusBlock(
    tone: StatusTone,
    word: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconPlace: IconPlace = IconPlace.Above,
    iconDraws: Boolean = false,
    line: String? = null,
    stats: List<Stat> = emptyList(),
    foot: (@Composable () -> Unit)? = null,
) {
    require(stats.size <= MOST_STATS) { "a status block shows at most $MOST_STATS stats, got ${stats.size}" }
    val colors = OttoTheme.colors
    val still = LocalReducedMotion.current
    val alarm = animateFloatAsState(if (tone == StatusTone.Alert) 1f else 0f, if (still) snap() else OttoMotion.clear.spec(), label = "alarm")
    val face = StatusFace(tone, word, icon, iconPlace, iconDraws, line, stats)
    Column(
        modifier
            .fillMaxWidth()
            .drawnFill(OttoTheme.shapes.card) { lerp(colors.card, colors.alert, alarm.value) }
            .padding(horizontal = OttoSize.statusSides, vertical = OttoSpace.block),
    ) {
        if (still) Face(face, turnsUp = false) else TurningFace(face)
        foot?.let {
            Spacer(Modifier.height(statsGap))
            it()
        }
    }
}

private data class StatusFace(
    val tone: StatusTone,
    val word: String,
    val icon: ImageVector?,
    val iconPlace: IconPlace,
    val iconDraws: Boolean,
    val line: String?,
    val stats: List<Stat>,
)

@Composable
private fun TurningFace(face: StatusFace) {
    AnimatedContent(
        face,
        Modifier.fillMaxWidth(),
        transitionSpec = {
            fadeIn(OttoMotion.arrive.spec(after = OttoMotion.leave.millis)) togetherWith fadeOut(OttoMotion.leave.spec()) using
                SizeTransform(clip = false) { _, _ -> OttoMotion.clear.spec() }
        },
        contentKey = { it.tone to it.word },
        label = "status",
    ) { shown ->
        val turnsUp = remember { transition.currentState == EnterExitState.PreEnter }
        val leaves = transition.targetState == EnterExitState.PostExit
        Box(if (leaves) Modifier.clearAndSetSemantics {} else Modifier) { Face(shown, turnsUp) }
    }
}

@Composable
private fun Face(face: StatusFace, turnsUp: Boolean) {
    val ink = if (face.tone == StatusTone.Alert) OttoTheme.colors.onAlert else OttoTheme.colors.ink
    val drawing = if (turnsUp && face.iconDraws) Modifier.drawsItself() else Modifier
    Column(Modifier.fillMaxWidth()) {
        when (face.iconPlace) {
            IconPlace.Above -> {
                face.icon?.let {
                    StatusIcon(it, ink, drawing)
                    Spacer(Modifier.height(wordGap))
                }
                StatusWord(face.word, ink)
            }
            IconPlace.Beside -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(wordGap)) {
                face.icon?.let { StatusIcon(it, ink, drawing) }
                StatusWord(face.word, ink)
            }
        }
        face.line?.let {
            Spacer(Modifier.height(OttoSpace.tight))
            Text(it, style = OttoTheme.type.body, color = ink)
        }
        if (face.stats.isNotEmpty()) {
            Spacer(Modifier.height(statsGap))
            Stats(face.stats, ink)
        }
    }
}

@Composable
private fun Modifier.drawsItself(): Modifier {
    val drawn = remember { Animatable(0f) }
    LaunchedEffect(drawn) { drawn.animateTo(1f, OttoMotion.checkDraws.spec(after = OttoMotion.leave.millis)) }
    return drawWithContent { clipRect(right = size.width * drawn.value) { this@drawWithContent.drawContent() } }
}

@Composable
private fun StatusIcon(icon: ImageVector, ink: Color, modifier: Modifier) {
    Icon(icon, contentDescription = null, modifier = modifier.size(OttoSize.statusIcon), tint = ink)
}

@Composable
private fun StatusWord(word: String, ink: Color) {
    Text(word, Modifier.semantics { heading() }, style = OttoTheme.type.state, color = ink)
}

@Composable
fun Stats(stats: List<Stat>, ink: Color) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        stats.forEachIndexed { index, stat ->
            val rule = if (index == 0) Modifier else Modifier.ruleOnLeft(ink).padding(start = statInset)
            val width = if (index == stats.lastIndex) Modifier.weight(1f) else Modifier.padding(end = statRoom)
            Column(width.fillMaxHeight().then(rule).semantics(mergeDescendants = true) {}) {
                Text(stat.label, style = OttoTheme.type.small, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stat.value, style = OttoTheme.type.subtitle, color = ink, maxLines = 1)
            }
        }
    }
}

fun Modifier.ruleOnLeft(color: Color) = drawBehind {
    drawRect(color, size = Size(OttoStroke.control.toPx(), size.height))
}

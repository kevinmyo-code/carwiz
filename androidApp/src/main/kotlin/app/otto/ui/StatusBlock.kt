package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
    line: String? = null,
    stats: List<Stat> = emptyList(),
    foot: (@Composable () -> Unit)? = null,
) {
    require(stats.size <= MOST_STATS) { "a status block shows at most $MOST_STATS stats, got ${stats.size}" }
    val colors = OttoTheme.colors
    val (fill, ink) = when (tone) {
        StatusTone.Alert -> colors.alert to colors.onAlert
        StatusTone.Plain -> colors.card to colors.ink
    }
    Column(
        modifier
            .fillMaxWidth()
            .background(fill, OttoTheme.shapes.card)
            .padding(horizontal = OttoSize.statusSides, vertical = OttoSpace.block),
    ) {
        when (iconPlace) {
            IconPlace.Above -> {
                icon?.let {
                    StatusIcon(it, ink)
                    Spacer(Modifier.height(wordGap))
                }
                StatusWord(word, ink)
            }
            IconPlace.Beside -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(wordGap)) {
                icon?.let { StatusIcon(it, ink) }
                StatusWord(word, ink)
            }
        }
        line?.let {
            Spacer(Modifier.height(OttoSpace.tight))
            Text(it, style = OttoTheme.type.body, color = ink)
        }
        if (stats.isNotEmpty()) {
            Spacer(Modifier.height(statsGap))
            Stats(stats, ink)
        }
        foot?.let {
            Spacer(Modifier.height(statsGap))
            it()
        }
    }
}

@Composable
private fun StatusIcon(icon: ImageVector, ink: Color) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(OttoSize.statusIcon), tint = ink)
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

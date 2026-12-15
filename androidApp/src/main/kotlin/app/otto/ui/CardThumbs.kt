package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme
import app.otto.voice.CallCard

private val square = 44.dp
private val squareGlyph = 22.dp

@Composable
fun CardThumbs(cards: List<CallCard>, shown: Int, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val row = rememberLazyListState()
    LaunchedEffect(shown) {
        if (shown >= 0) row.animateScrollToItem(shown)
    }
    LazyRow(
        modifier.fillMaxWidth().heightIn(min = OttoSize.touch).selectableGroup(),
        state = row,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(cards) { index, card -> Thumb(card, picked = index == shown) { onPick(index) } }
    }
}

@Composable
private fun Thumb(card: CallCard, picked: Boolean, onPick: () -> Unit) {
    val colors = OttoTheme.colors
    val label = cardLabel(card)
    Box(
        Modifier.size(OttoSize.touch).selectable(selected = picked, role = Role.Tab, onClick = onPick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(square)
                .background(if (picked) colors.ink else Color.Transparent, OttoTheme.shapes.tag)
                .border(OttoStroke.control, colors.line, OttoTheme.shapes.tag),
            contentAlignment = Alignment.Center,
        ) {
            Icon(glyph(card), contentDescription = null, tint = if (picked) colors.onInk else colors.ink, modifier = Modifier.size(squareGlyph))
        }
    }
}

@Composable
private fun cardLabel(card: CallCard): String = when (card) {
    is CallCard.TroubleCode -> "${stringResource(R.string.card_code_label)} ${card.code}"
    is CallCard.Gauge -> "${stringResource(R.string.card_live_label)} ${card.name}"
}

@Composable
private fun glyph(card: CallCard): ImageVector = when (card) {
    is CallCard.TroubleCode -> OttoIcons.Engine
    is CallCard.Gauge -> OttoIcons.Gauge
}

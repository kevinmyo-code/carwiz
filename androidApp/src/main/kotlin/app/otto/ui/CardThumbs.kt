package app.otto.ui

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.voice.CallCard

@Composable
fun CardThumbs(cards: List<CallCard>, shown: Int, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    val row = rememberLazyListState()
    LaunchedEffect(shown) {
        if (shown >= 0) row.animateScrollToItem(shown)
    }
    LazyRow(
        modifier.fillMaxWidth().heightIn(min = OttoSize.touch).selectableGroup(),
        state = row,
        horizontalArrangement = Arrangement.spacedBy(OttoSpace.near - (OttoSize.touch - OttoSize.cardDot), Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(cards) { index, card -> Thumb(card, picked = index == shown) { onPick(index) } }
    }
}

@Composable
private fun Thumb(card: CallCard, picked: Boolean, onPick: () -> Unit) {
    val label = cardLabel(card)
    Box(
        Modifier.size(OttoSize.touch).selectable(selected = picked, role = Role.Tab, onClick = onPick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        KeyDisc(glyph(card), on = picked, OttoSize.cardDot, OttoSize.cardDotIcon)
    }
}

@Composable
private fun cardLabel(card: CallCard): String = when (card) {
    is CallCard.TroubleCode -> "${stringResource(R.string.card_code_label)} ${card.code}"
    is CallCard.Gauge -> "${stringResource(R.string.card_live_label)} ${card.name}"
    is CallCard.ServiceHistory -> stringResource(R.string.logbook)
    is CallCard.Upcoming -> stringResource(R.string.maintenance_upcoming)
    is CallCard.Facts -> "${stringResource(factsLabel(card.topic))} ${card.title}"
    is CallCard.FreezeFrame -> "${stringResource(R.string.card_frame_label)} ${card.frame.code}"
    is CallCard.GuidedTest -> "${stringResource(R.string.card_test_label)} ${card.code}"
    is CallCard.LeakHunt -> "${stringResource(R.string.card_leak_label)} ${card.map.title}"
    is CallCard.Misfire -> "${stringResource(R.string.card_misfire_label)} ${card.map.code}"
    is CallCard.WebPages -> stringResource(R.string.card_pages_label)
    is CallCard.Adapter -> "${stringResource(R.string.card_adapter_label)} ${card.pick.name}"
    is CallCard.Report -> stringResource(R.string.card_report_label)
}

@Composable
private fun glyph(card: CallCard): ImageVector = when (card) {
    is CallCard.TroubleCode -> OttoIcons.Engine
    is CallCard.Gauge -> OttoIcons.Gauge
    is CallCard.ServiceHistory -> OttoIcons.PastCalls
    is CallCard.Upcoming -> OttoIcons.Check
    is CallCard.Facts -> factsGlyph(card.topic)
    is CallCard.FreezeFrame -> OttoIcons.Gauge
    is CallCard.GuidedTest -> OttoIcons.Check
    is CallCard.LeakHunt -> OttoIcons.Engine
    is CallCard.Misfire -> OttoIcons.Engine
    is CallCard.WebPages -> OttoIcons.Link
    is CallCard.Adapter -> OttoIcons.Link
    is CallCard.Report -> OttoIcons.Send
}

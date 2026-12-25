package app.otto.ui

import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.otto.theme.OttoSpace
import app.otto.voice.CardDeck
import kotlinx.coroutines.launch

@Composable
fun FocusStage(deck: CardDeck, modifier: Modifier = Modifier, onSendReport: () -> Unit = {}) {
    val pager = rememberPagerState(initialPage = deck.front.coerceAtLeast(0)) { deck.cards.size }
    val still = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    var picked by remember(deck.shows) { mutableStateOf(false) }
    LaunchedEffect(deck.shows, deck.front) {
        if (!picked && deck.front >= 0) pager.turnTo(deck.front, still)
    }
    LaunchedEffect(pager, deck.shows) {
        pager.interactionSource.interactions.collect { if (it is DragInteraction.Start) picked = true }
    }
    Column(
        modifier.padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.block),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.row),
    ) {
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { index ->
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val room = maxHeight
                Column(Modifier.verticalScroll(rememberScrollState())) { CallCardView(deck.cards[index], Modifier.heightIn(min = room), deck.voice, onSendReport) }
            }
        }
        if (deck.cards.isNotEmpty()) CardThumbs(deck.cards, pager.targetPage, onPick = {
            picked = true
            scope.launch { pager.turnTo(it, still) }
        })
    }
}

private suspend fun PagerState.turnTo(page: Int, still: Boolean) {
    if (still) scrollToPage(page) else animateScrollToPage(page)
}

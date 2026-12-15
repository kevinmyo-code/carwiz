package app.otto.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.otto.theme.OttoSpace
import app.otto.voice.CardDeck

private const val CARD_FADE_MS = 300

@Composable
fun FocusStage(deck: CardDeck, modifier: Modifier = Modifier) {
    var picked by remember(deck.shows) { mutableStateOf<Int?>(null) }
    val shown = picked ?: deck.front
    Column(
        modifier.padding(start = OttoSpace.gutter, end = OttoSpace.gutter, top = OttoSpace.near),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.row),
    ) {
        ShownCard(deck, shown, Modifier.weight(1f).fillMaxWidth())
        if (deck.cards.isNotEmpty()) CardThumbs(deck.cards, shown, onPick = { picked = it })
    }
}

@Composable
private fun ShownCard(deck: CardDeck, shown: Int, modifier: Modifier) {
    val still = LocalReducedMotion.current
    AnimatedContent(
        targetState = shown,
        modifier = modifier,
        transitionSpec = { (if (still) EnterTransition.None else fadeIn(tween(CARD_FADE_MS))) togetherWith ExitTransition.None },
        label = "card",
    ) { index ->
        deck.cards.getOrNull(index)?.let { card ->
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val room = maxHeight
                Column(Modifier.verticalScroll(rememberScrollState())) { CallCardView(card, Modifier.heightIn(min = room)) }
            }
        }
    }
}

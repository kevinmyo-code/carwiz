package app.otto.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import app.otto.theme.OttoMotion
import app.otto.theme.OttoSize

private class Seen<K>(var keys: Set<K>)

@Composable
fun <K> newcomers(list: Any, keys: List<K>): List<K> {
    val seen = remember(list) { Seen(keys.toSet()) }
    val new = keys.filterNot(seen.keys::contains)
    SideEffect { seen.keys = keys.toSet() }
    return new
}

@Composable
fun Modifier.arrivesInTurn(place: Int): Modifier {
    val turn = remember { place }
    if (turn < 0 || LocalReducedMotion.current) return this
    val arrived = remember { Animatable(0f) }
    LaunchedEffect(arrived) { arrived.animateTo(1f, OttoMotion.arrive.spec(after = turn * OttoMotion.STAGGER)) }
    return graphicsLayer {
        alpha = arrived.value
        translationY = (1f - arrived.value) * OttoSize.detailRises.toPx()
    }
}

package app.otto.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoMotion

private val pageSlide = 32.dp

@Composable
fun KeepsPlace(route: Route, modifier: Modifier = Modifier, screen: @Composable (shown: Route, leaving: Boolean) -> Unit) {
    val places = rememberSaveableStateHolder()
    var kept by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val turn = updateTransition(route, "page")
    val still = LocalReducedMotion.current
    val slide = with(LocalDensity.current) { pageSlide.roundToPx() }
    turn.AnimatedContent(
        modifier,
        transitionSpec = { if (still) ContentTransform(EnterTransition.None, ExitTransition.None, sizeTransform = null) else pageTurn(if (initialState.leadsBackTo(targetState)) -slide else slide) },
        contentKey = Route::page,
    ) { shown ->
        val leaving = shown.page != route.page
        OnItsWayOut(leaving) {
            places.SaveableStateProvider(Route.saved(shown)) { screen(shown, leaving) }
        }
    }
    val settled = turn.currentState == route
    LaunchedEffect(route, settled) {
        if (!settled) return@LaunchedEffect
        val wayBack = generateSequence(route) { it.back }.map(Route::saved).toList()
        (kept - wayBack.toSet()).forEach(places::removeState)
        kept = wayBack
    }
}

private fun pageTurn(from: Int): ContentTransform {
    val fade = fadeIn(OttoMotion.arrive.spec(OttoMotion.PAGE_ARRIVES_AFTER))
    val slide = slideInHorizontally(OttoMotion.arrive.spec(OttoMotion.PAGE_ARRIVES_AFTER)) { from }
    return ContentTransform(fade + slide, fadeOut(OttoMotion.pageLeave.spec()), sizeTransform = null)
}

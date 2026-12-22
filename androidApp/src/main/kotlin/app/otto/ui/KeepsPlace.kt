package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue

@Composable
fun KeepsPlace(route: Route, screen: @Composable () -> Unit) {
    val places = rememberSaveableStateHolder()
    var kept by rememberSaveable { mutableStateOf(emptyList<String>()) }
    places.SaveableStateProvider(Route.saved(route), screen)
    LaunchedEffect(route) {
        val wayBack = generateSequence(route) { it.back }.map(Route::saved).toList()
        (kept - wayBack.toSet()).forEach(places::removeState)
        kept = wayBack
    }
}

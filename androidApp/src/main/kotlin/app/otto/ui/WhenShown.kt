package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.LifecycleStartEffect

@Composable
fun WhenShown(onShown: () -> Unit) {
    val shown by rememberUpdatedState(onShown)
    LifecycleStartEffect(Unit) {
        shown()
        onStopOrDispose {}
    }
}

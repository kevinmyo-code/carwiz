package app.otto.ui

import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun LightBarIcons(window: Window) {
    val view = LocalView.current
    DisposableEffect(window, view) {
        val bars = WindowCompat.getInsetsController(window, view)
        val darkStatusIcons = bars.isAppearanceLightStatusBars
        val darkNavigationIcons = bars.isAppearanceLightNavigationBars
        bars.isAppearanceLightStatusBars = false
        bars.isAppearanceLightNavigationBars = false
        onDispose {
            bars.isAppearanceLightStatusBars = darkStatusIcons
            bars.isAppearanceLightNavigationBars = darkNavigationIcons
        }
    }
}

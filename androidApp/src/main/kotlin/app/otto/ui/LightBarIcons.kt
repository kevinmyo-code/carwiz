package app.otto.ui

import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import app.otto.theme.OttoTheme

@Composable
fun LightBarIcons(window: Window) {
    val darkPage = OttoTheme.colors.page.luminance() < 0.5f
    val view = LocalView.current
    DisposableEffect(window, view, darkPage) {
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = false
        bars.isAppearanceLightNavigationBars = false
        onDispose {
            bars.isAppearanceLightStatusBars = !darkPage
            bars.isAppearanceLightNavigationBars = !darkPage
        }
    }
}

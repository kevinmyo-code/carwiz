package app.otto.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.zIndex
import app.otto.theme.OttoTheme

private const val APP = "app"

@Composable
fun CallStage(onCall: Boolean, modifier: Modifier = Modifier, app: @Composable (leaving: Boolean) -> Unit, call: @Composable (leaving: Boolean, fold: CallFold) -> Unit) {
    val doors = remember { CallDoors() }
    val fold = remember { CallFold(onCall, doors) }
    val still = LocalReducedMotion.current
    val kept = rememberSaveableStateHolder()
    val page = rememberGraphicsLayer()
    val face = rememberDialFace()
    val jade = OttoTheme.colors.callPage
    val onJade = OttoTheme.colors.onCall
    val inPlace = onCall && fold.covers
    if (still) SideEffect { fold.settle(onCall) } else LaunchedEffect(onCall) { if (onCall) fold.open() else fold.close() }
    CompositionLocalProvider(LocalCallDoors provides doors, LocalCallFold provides fold) {
        Box(
            with(fold) { modifier.asStage() }.drawWithContent {
                drawContent()
                if (fold.shows && !inPlace) with(fold) { drawFold(page, face, jade, onJade) }
            },
        ) {
            if (onCall || fold.shows && !still) {
                val recorded = Modifier.drawWithContent {
                    if (inPlace) {
                        drawRect(jade)
                        drawContent()
                    } else {
                        page.record { this@drawWithContent.drawContent() }
                    }
                }
                OnItsWayOut(leaving = !onCall, Modifier.zIndex(if (onCall) 1f else -1f).fillMaxSize().then(recorded).graphicsLayer {}) { call(!onCall, fold) }
            }
            if (!inPlace && !(onCall && still)) {
                kept.SaveableStateProvider(APP) {
                    OnItsWayOut(leaving = onCall, Modifier.fillMaxSize().graphicsLayer {}) { app(onCall) }
                }
            }
        }
    }
}

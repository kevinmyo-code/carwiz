package app.otto.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

private const val MOST_OF_THE_SCREEN = 0.94f
private const val RISE_MS = 200
private val rise = 24.dp

@Composable
fun Sheet(
    title: String,
    onDismiss: () -> Unit,
    buttons: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DrawOwnScrim()
        BoxWithConstraints(Modifier.fillMaxSize().background(OttoTheme.colors.scrim).imePadding()) {
            val tallest = maxHeight * MOST_OF_THE_SCREEN
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth().clickable(interactionSource = null, indication = null, onClick = onDismiss))
                Rising {
                    Column(Modifier.fillMaxWidth().heightIn(max = tallest).background(OttoTheme.colors.card)) {
                        HorizontalDivider(thickness = OttoStroke.sheet, color = OttoTheme.colors.bezel)
                        Column(
                            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(OttoSpace.gutter),
                            verticalArrangement = Arrangement.spacedBy(OttoSpace.gutter),
                        ) {
                            Text(title, style = OttoTheme.type.title, color = OttoTheme.colors.ink)
                            content()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(OttoSpace.row), content = buttons)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawOwnScrim() {
    val window = (LocalView.current.parent as DialogWindowProvider).window
    SideEffect { window.setDimAmount(0f) }
}

@Composable
private fun Rising(content: @Composable () -> Unit) {
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    val risePx = with(LocalDensity.current) { rise.roundToPx() }
    val enter = if (LocalReducedMotion.current) {
        EnterTransition.None
    } else {
        fadeIn(tween(RISE_MS, easing = EaseOut)) + slideInVertically(tween(RISE_MS, easing = EaseOut)) { risePx }
    }
    AnimatedVisibility(visibleState = shown, enter = enter) { content() }
}

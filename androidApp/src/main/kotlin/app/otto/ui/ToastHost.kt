package app.otto.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import app.otto.theme.OttoMotion
import app.otto.theme.OttoSize
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

val LocalToastRise = compositionLocalOf { Duration.ZERO }

@Composable
fun <T : Any> ToastHost(note: T?, modifier: Modifier = Modifier, toast: @Composable (T) -> Unit) {
    val still = LocalReducedMotion.current
    val last = heldWhile(leaving = note == null, note)
    val (rises, sinks) = with(LocalDensity.current) { OttoSize.toastRises.roundToPx() to OttoSize.toastSinks.roundToPx() }
    AnimatedVisibility(
        visible = note != null,
        modifier = modifier,
        enter = if (still) EnterTransition.None else fadeIn(OttoMotion.arrive.spec()) + slideInVertically(OttoMotion.arrive.spec()) { rises },
        exit = if (still) ExitTransition.None else fadeOut(OttoMotion.leave.spec()) + slideOutVertically(OttoMotion.leave.spec()) { sinks },
        label = "toast",
    ) {
        CompositionLocalProvider(LocalToastRise provides if (still) Duration.ZERO else OttoMotion.arrive.millis.milliseconds) {
            Box(if (note == null) Modifier.takesNoTaps { true }.clearAndSetSemantics {} else Modifier) { last?.let { toast(it) } }
        }
    }
}

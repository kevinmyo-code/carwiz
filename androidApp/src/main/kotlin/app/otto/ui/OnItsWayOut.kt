package app.otto.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics

@Composable
fun OnItsWayOut(leaving: Boolean, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val deaf by rememberUpdatedState(leaving)
    val unheard = if (leaving) Modifier.clearAndSetSemantics {} else Modifier
    val unseen = if (leaving && LocalReducedMotion.current) Modifier.alpha(0f) else Modifier
    Box(modifier.takesNoTaps { deaf }.then(unheard).then(unseen), propagateMinConstraints = true, content = content)
}

fun Modifier.takesNoTaps(deaf: () -> Boolean): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { if (deaf()) it.consume() }
    }
}

private class Held<T>(var value: T)

@Composable
fun <T> heldWhile(leaving: Boolean, now: T): T {
    val held = remember { Held(now) }
    SideEffect { if (!leaving) held.value = now }
    return if (leaving) held.value else now
}

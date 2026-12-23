package app.otto.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import app.otto.theme.OttoMotion

private const val WOUND = 170f

private val runsBackAndWinds = infiniteRepeatable(
    keyframes {
        durationMillis = OttoMotion.dialRunsBack.millis + OttoMotion.DIAL_RESTS + OttoMotion.dialWinds.millis
        WOUND at 0 using OttoMotion.dialRunsBack.easing
        0f at OttoMotion.dialRunsBack.millis
        0f at OttoMotion.dialRunsBack.millis + OttoMotion.DIAL_RESTS using OttoMotion.dialWinds.easing
    },
)

@Composable
fun rememberDialTurn(thinking: Boolean): () -> Float {
    val still = LocalReducedMotion.current
    val turn = remember { Animatable(0f) }
    LaunchedEffect(thinking, still) {
        when {
            still -> turn.snapTo(0f)
            thinking -> {
                turn.animateTo(WOUND, OttoMotion.dialWinds.spec())
                turn.animateTo(WOUND, runsBackAndWinds)
            }
            turn.value != 0f -> turn.animateTo(0f, OttoMotion.dialSettles.spec())
        }
    }
    return remember(still) { if (still) { -> 0f } else { -> turn.value } }
}

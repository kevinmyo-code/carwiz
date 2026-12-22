package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import app.otto.R
import app.otto.theme.OttoMotion
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private val liveWords = listOf(R.string.call_ringing, R.string.call_listening, R.string.call_thinking, R.string.call_talking)

@Composable
fun CallStateBlock(look: CallLook, @StringRes hint: Int?) {
    val onCall = OttoTheme.colors.onCall
    Column(Modifier.fillMaxWidth().padding(horizontal = OttoSpace.section).padding(top = OttoSpace.near)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val word = stringResource(look.word)
            StateWord(word)
            CallDial(
                shown = dialFitsBeside(word, constraints.maxWidth),
                thinking = look.motion == MeterMotion.Thinking,
                modifier = Modifier.matchParentSize().wrapContentHeight(unbounded = true),
            )
        }
        CallMeter(look.motion, MeterSurface.Call, Modifier.padding(top = OttoSize.meterAbove))
        hint?.let { Text(stringResource(it), Modifier.padding(top = OttoSpace.near), style = OttoTheme.type.small, color = onCall) }
    }
}

@Composable
private fun StateWord(word: String) {
    val still = LocalReducedMotion.current
    val heard = Modifier.clearAndSetSemantics {
        liveRegion = LiveRegionMode.Polite
        text = AnnotatedString(word)
    }
    AnimatedContent(
        word,
        heard,
        transitionSpec = {
            val turn = if (still) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(OttoMotion.wordArrives.spec(OttoMotion.WORD_ARRIVES_AFTER)) togetherWith fadeOut(OttoMotion.wordLeaves.spec())
            }
            turn using null
        },
        contentAlignment = Alignment.CenterStart,
        label = "state word",
    ) { Text(it, style = OttoTheme.type.hero, color = OttoTheme.colors.onCall) }
}

@Composable
private fun CallDial(shown: Boolean, thinking: Boolean, modifier: Modifier) {
    val still = LocalReducedMotion.current
    val fold = LocalCallFold.current
    val turn = rememberDialTurn(thinking)
    SideEffect { fold?.turning(turn) }
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        AnimatedVisibility(
            shown,
            enter = if (still) EnterTransition.None else fadeIn(OttoMotion.wordArrives.spec(OttoMotion.WORD_ARRIVES_AFTER)),
            exit = if (still) ExitTransition.None else fadeOut(OttoMotion.wordLeaves.spec()),
            label = "dial",
        ) {
            val landing = fold?.run { Modifier.asDialLanding() } ?: Modifier
            DialMark(OttoTheme.colors.onCall, landing.size(OttoSize.callDial), drawn = { fold?.dialHasLanded() ?: true }, turn = turn)
        }
    }
}

@Composable
private fun dialFitsBeside(word: String, width: Int): Boolean {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val hero = OttoTheme.type.hero
    val words = liveWords.map { stringResource(it) } + word
    return remember(measurer, density, hero, words, width) {
        val beside = with(density) { (OttoSize.callDial + OttoSpace.apart).roundToPx() }
        words.maxOf { measurer.measure(it, hero, softWrap = false).size.width } + beside <= width
    }
}

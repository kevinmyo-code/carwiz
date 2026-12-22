package app.otto.theme

import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween

class Move(val millis: Int, val easing: Easing) {
    fun <T> spec(after: Int = 0): TweenSpec<T> = tween(millis, after, easing)
}

object OttoMotion {
    val arrive = Move(250, LinearOutSlowInEasing)
    val leave = Move(150, LinearOutSlowInEasing)
    val pageLeave = Move(90, LinearEasing)
    const val PAGE_ARRIVES_AFTER = 50
    val callOpen = Move(380, FastOutSlowInEasing)
    val callClose = Move(320, FastOutSlowInEasing)
    const val CALL_WORDS_AFTER = 160
    val clear = Move(600, FastOutSlowInEasing)
    val checkDraws = Move(380, FastOutSlowInEasing)
    const val LOOP = 1_800
    val scanPass = Move(LOOP, FastOutSlowInEasing)
    val breath = Move(LOOP / 2, FastOutSlowInEasing)
    val arcsPass = Move(LOOP, LinearEasing)
    val arcLights: Easing = FastOutSlowInEasing
    const val PLACEHOLDER_AFTER = 300
    const val STAGGER = 70
    const val GLIDE_AT_MOST = 1_000

    fun glide(millis: Int) = Move(millis, LinearEasing)

    val sheet = Move(200, EaseOut)

    val wordLeaves = Move(120, LinearOutSlowInEasing)
    val wordArrives = Move(180, LinearOutSlowInEasing)
    const val WORD_ARRIVES_AFTER = 80

    val dialWinds = Move(800, FastOutSlowInEasing)
    val dialRunsBack = Move(1_000, FastOutSlowInEasing)
    const val DIAL_RESTS = 200
    val dialSettles = Move(350, FastOutSlowInEasing)

    val meterEases = Move(200, FastOutSlowInEasing)
    val ringHalf = Move(250, FastOutSlowInEasing)
    val listenHalf = Move(800, FastOutSlowInEasing)
    val thinkSweep = Move(LOOP, LinearEasing)
    const val SHORTEST_BEAT = 800
    const val BEAT_SPREAD = 501

    fun talkHalf(beat: Int) = Move(beat / 2, FastOutSlowInEasing)
}

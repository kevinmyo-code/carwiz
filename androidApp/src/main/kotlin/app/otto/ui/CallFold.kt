package app.otto.ui

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.util.lerp
import app.otto.theme.Move
import app.otto.theme.OttoMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val DOOR_WORDS_ARE_GONE_AT = 0.15f
private const val BARS_ARE_JADE_AT = 0.5f
private val wordsShowFrom = OttoMotion.callOpen.run { easing.transform(OttoMotion.CALL_WORDS_AFTER / millis.toFloat()) }

val LocalCallFold = staticCompositionLocalOf<CallFold?> { null }

@Stable
class CallFold(onCall: Boolean, private val doors: CallDoors) {
    private var spread by mutableFloatStateOf(if (onCall) 1f else 0f)
    private var shade by mutableFloatStateOf(1f)
    private var door by mutableStateOf<CallDoor?>(null)
    private var flies by mutableStateOf(false)
    private var lastPlace: DoorPlace? = null
    private var stage: LayoutCoordinates? = null
    private var landing: LayoutCoordinates? = null
    private var turn: () -> Float = { 0f }

    val shows by derivedStateOf { spread > 0f && shade > 0f }
    val covers by derivedStateOf { spread == 1f && shade == 1f }
    val reachesTheBars by derivedStateOf { spread > BARS_ARE_JADE_AT && shade > BARS_ARE_JADE_AT }
    private val carriesTheDial by derivedStateOf { flies && !covers }

    fun Modifier.asStage(): Modifier = onPlaced { stage = it }

    fun Modifier.asDialLanding(): Modifier = onPlaced { landing = it }

    fun turning(turn: () -> Float) {
        this.turn = turn
    }

    fun dialHasLanded(): Boolean = !carriesTheDial

    fun carries(door: CallDoor): Boolean = shows && this.door === door

    fun settle(onCall: Boolean) {
        spread = if (onCall) 1f else 0f
        shade = 1f
        follow(null)
    }

    suspend fun open() {
        if (covers) return
        if (!shows) {
            follow(stage?.let(doors::toOpen))
            shade = if (door == null) 0f else 1f
            spread = if (door == null) 1f else 0f
        }
        coroutineScope {
            launch { grow(1f, OttoMotion.callOpen) }
            launch { fade(1f, OttoMotion.arrive) }
        }
        follow(null)
    }

    suspend fun close() {
        if (!shows) return
        if (covers) {
            withFrameNanos {}
            follow(stage?.let(doors::toClose))
        }
        if (door == null) fade(0f, OttoMotion.leave) else grow(0f, OttoMotion.callClose)
        follow(null)
    }

    private fun follow(next: CallDoor?) {
        door = next
        lastPlace = null
        flies = placeOfTheDoor()?.dial != null
    }

    private suspend fun grow(to: Float, move: Move) = animate(spread, to, animationSpec = move.spec()) { value, _ -> spread = value }

    private suspend fun fade(to: Float, move: Move) = animate(shade, to, animationSpec = move.spec()) { value, _ -> shade = value }

    fun DrawScope.drawFold(page: GraphicsLayer, face: DialFace, jade: Color, onJade: Color) {
        val from = placeOfTheDoor()
        val full = size.toRect()
        val open = lerp(from?.frame ?: full, full, spread)
        val corner = lerp(from?.let { cornerOf(it.frame.size) } ?: 0f, 0f, spread)
        val outline = Path().apply { addRoundRect(RoundRect(open, CornerRadius(corner))) }
        val leftOfTheDoor = (1f - spread / DOOR_WORDS_ARE_GONE_AT).coerceAtLeast(0f)
        drawPath(outline, jade, alpha = shade)
        clipPath(outline) {
            door?.words?.takeUnless { it.isReleased }?.let { words ->
                words.alpha = leftOfTheDoor
                translate(from?.frame?.left ?: 0f, from?.frame?.top ?: 0f) { drawLayer(words) }
            }
            page.alpha = shade * ((spread - wordsShowFrom) / (1f - wordsShowFrom)).coerceIn(0f, 1f)
            drawLayer(page)
            val away = from?.dial ?: return@clipPath
            val home = landingPlace()
            with(face) { if (home == null) drawDial(away, onJade, alpha = leftOfTheDoor) else drawDial(lerp(away, home, spread), onJade, turn() * spread, shade) }
        }
    }

    private fun placeOfTheDoor(): DoorPlace? {
        val here = door ?: return lastPlace
        return (stage?.let(here::placeIn) ?: lastPlace).also { lastPlace = it }
    }

    private fun DrawScope.cornerOf(frame: Size): Float = door?.shape?.topStart?.toPx(frame, this) ?: 0f

    private fun landingPlace(): Rect? = stage?.let { landing?.boxIn(it, clipped = false) }
}

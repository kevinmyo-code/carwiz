package app.otto.ui

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced

enum class DoorKind { Block, Pill, Bar }

class CallDoor(val kind: DoorKind, val shape: CornerBasedShape, val words: GraphicsLayer, private val fold: CallFold?) {
    private var frame: LayoutCoordinates? = null
    private var dial: LayoutCoordinates? = null

    fun Modifier.asDoor(): Modifier = onPlaced { frame = it }.drawWithContent {
        if (isCarried()) words.record { this@drawWithContent.drawContent() } else drawContent()
    }

    fun Modifier.asDoorDial(): Modifier = onPlaced { dial = it }

    fun isCarried(): Boolean = fold?.carries(this) == true

    fun placeIn(stage: LayoutCoordinates): DoorPlace? {
        val seen = frame?.boxIn(stage, clipped = true)?.takeUnless(Rect::isEmpty) ?: return null
        return DoorPlace(seen, dial?.boxIn(stage, clipped = false))
    }
}

data class DoorPlace(val frame: Rect, val dial: Rect?)

class CallDoors {
    private val present = mutableListOf<CallDoor>()
    private var tapped: CallDoor? = null

    fun tap(door: CallDoor) {
        tapped = door
    }

    fun toOpen(stage: LayoutCoordinates): CallDoor? =
        (listOfNotNull(tapped) + present.sortedBy(CallDoor::kind)).firstOrNull { it in present && it.placeIn(stage) != null }.also { tapped = null }

    fun toClose(stage: LayoutCoordinates): CallDoor? = present.lastOrNull { it.kind == DoorKind.Block && it.placeIn(stage) != null }

    fun add(door: CallDoor) {
        present += door
    }

    fun remove(door: CallDoor) {
        present -= door
    }
}

val LocalCallDoors = staticCompositionLocalOf<CallDoors?> { null }

@Composable
fun rememberCallDoor(kind: DoorKind, shape: CornerBasedShape): CallDoor {
    val doors = LocalCallDoors.current
    val fold = LocalCallFold.current
    val words = rememberGraphicsLayer()
    val door = remember(kind, shape, words, fold) { CallDoor(kind, shape, words, fold) }
    DisposableEffect(doors, door) {
        doors?.add(door)
        onDispose { doors?.remove(door) }
    }
    return door
}

fun LayoutCoordinates.boxIn(stage: LayoutCoordinates, clipped: Boolean): Rect? =
    if (isAttached && stage.isAttached) stage.localBoundingBoxOf(this, clipBounds = clipped) else null

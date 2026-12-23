package app.otto.walk

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.LifecycleOwner
import app.otto.garage.walk.PhoneAim
import app.otto.garage.walk.WalkFrame
import app.otto.garage.walk.WalkRing
import app.otto.garage.walk.WalkShot
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import okio.Path
import okio.Path.Companion.toOkioPath

const val PICTURE = "picture"
val walkFrame = WalkFrame(2048, 1536, focalPx = 1500.0)

fun walkShot(ring: WalkRing = WalkRing.Low, slot: Int) =
    WalkShot(ring, slot, heading = slot * 10.0, pitch = 1.5, at = Instant.parse("2026-12-22T15:00:00Z"))

@Suppress("RedundantSuspendModifier")
suspend fun takeAPhoto(into: Path): WalkFrame {
    into.toFile().writeBytes("photo ${into.name.removeSuffix(".next")}".toByteArray())
    return walkFrame
}

class FakeWalkCamera : WalkCamera {
    var broken = CompletableDeferred<WalkCameraFailure>()
    var running = false
        private set
    var takes = 0
        private set
    var onTake: suspend (Path) -> WalkFrame = ::takeAPhoto

    override suspend fun runUntilItFails(owner: LifecycleOwner): WalkCameraFailure {
        running = true
        try {
            return broken.await()
        } finally {
            running = false
        }
    }

    override suspend fun take(into: File): WalkFrame {
        takes++
        return onTake(into.toOkioPath())
    }

    @Composable
    override fun Picture(modifier: Modifier) = Box(modifier.testTag(PICTURE))
}

class FakeWalkMotion(override val isOnThisPhone: Boolean = true) : WalkMotion {
    override val aims = MutableSharedFlow<PhoneAim>(extraBufferCapacity = 64)
    private var now = Duration.ZERO

    fun aim(heading: Double, pitch: Double, turnRate: Double = 5.0, after: Duration = 300.milliseconds) {
        now += after
        check(aims.tryEmit(PhoneAim(heading.mod(360.0), pitch, turnRate, now))) { "nobody reads the sensors" }
    }
}

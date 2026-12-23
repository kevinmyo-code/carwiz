package app.otto.walk

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.LifecycleOwner
import app.otto.garage.walk.PhoneAim
import app.otto.garage.walk.WalkFrame
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.Flow

class WalkCameraFailure(message: String, cause: Throwable? = null) : IOException(message, cause)

interface WalkCamera {
    suspend fun runUntilItFails(owner: LifecycleOwner): WalkCameraFailure

    suspend fun take(into: File): WalkFrame

    @Composable
    fun Picture(modifier: Modifier)
}

interface WalkMotion {
    val isOnThisPhone: Boolean

    val aims: Flow<PhoneAim>
}

class WalkGear(val camera: WalkCamera, val motion: WalkMotion)

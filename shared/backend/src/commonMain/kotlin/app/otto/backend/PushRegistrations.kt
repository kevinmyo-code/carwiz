package app.otto.backend

import app.otto.voice.VehicleKey
import kotlinx.coroutines.flow.StateFlow

data class PushSignup(val token: String, val timeZone: String, val recallAlerts: Boolean, val cars: List<VehicleKey>)

sealed interface PushSent {
    data object Stored : PushSent

    data class Refused(val why: String) : PushSent

    data class Failed(val why: String) : PushSent
}

interface PushRegistrations {
    val timesInstallForgotten: StateFlow<Int>

    suspend fun register(signup: PushSignup): PushSent
}

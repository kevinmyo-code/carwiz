package app.otto.backend

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object NoPushServer : PushRegistrations {
    override val timesInstallForgotten: StateFlow<Int> = MutableStateFlow(0)

    override suspend fun register(signup: PushSignup): PushSent = PushSent.Refused("this build has no OTTO_BACKEND_URL, so it has no Otto backend")
}

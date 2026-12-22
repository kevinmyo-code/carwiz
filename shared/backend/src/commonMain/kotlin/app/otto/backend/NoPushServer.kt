package app.otto.backend

object NoPushServer : PushRegistrations {
    override suspend fun register(signup: PushSignup): PushSent = PushSent.Refused("this build has no OTTO_BACKEND_URL, so it has no Otto backend")
}

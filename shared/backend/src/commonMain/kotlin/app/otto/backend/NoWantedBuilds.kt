package app.otto.backend

object NoWantedBuilds : WantedBuildsSource {
    override suspend fun current(): WantedBuilds = WantedBuilds(minimum = null, recommended = null, storeUrl = null)
}

package app.otto.backend

data class WantedBuilds(val minimum: Int?, val recommended: Int?, val storeUrl: String?)

fun interface WantedBuildsSource {
    suspend fun current(): WantedBuilds
}

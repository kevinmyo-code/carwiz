package app.otto.voice

import kotlin.time.Instant

sealed interface CarSnapshot {
    data object NoCar : CarSnapshot

    data class NotScanned(val car: String) : CarSnapshot

    data class Scanned(val car: String, val at: Instant, val codes: List<CarCode>, val notRead: List<String>) : CarSnapshot
}

val CarSnapshot.name: String?
    get() = when (this) {
        CarSnapshot.NoCar -> null
        is CarSnapshot.NotScanned -> car
        is CarSnapshot.Scanned -> car
    }

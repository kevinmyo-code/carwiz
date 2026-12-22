package app.otto.garage.walk

import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val VERSION = 1
private val json = Json { encodeDefaults = true }

@Serializable
data class WalkShot(val ring: WalkRing, val slot: Int, val heading: Double, val pitch: Double, val at: Instant, val file: String = ring.photoName(slot)) {
    init {
        require(slot in 0 until SLOTS) { "no slot is number $slot" }
        require(file == ring.photoName(slot)) { "$file is not the photo of $ring slot $slot" }
    }
}

@Serializable
data class WalkFrame(val width: Int, val height: Int, val focalPx: Double?)

@Serializable
data class WalkRecord(val frame: WalkFrame, val shots: List<WalkShot>, val version: Int = VERSION) {
    init {
        require(version == VERSION) { "walk version $version is not known" }
    }

    val walk: CarWalk get() = shots.fold(CarWalk()) { walk, shot -> walk.with(shot.ring, shot.slot) }

    fun with(shot: WalkShot, frame: WalkFrame): WalkRecord = WalkRecord(frame, shots.filterNot { it.file == shot.file } + shot)

    fun encoded(): String = json.encodeToString(serializer(), this)

    companion object {
        fun parse(text: String): WalkRecord? = try {
            json.decodeFromString(serializer(), text)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}

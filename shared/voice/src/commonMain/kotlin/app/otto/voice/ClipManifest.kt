package app.otto.voice

import kotlinx.serialization.Serializable

@Serializable
data class ClipManifest(val model: String, val voice: String, val rate: Int, val clips: List<ManifestClip>)

@Serializable
data class ManifestClip(
    val id: String,
    val kind: ClipKind,
    val words: String,
    val take: Int,
    val file: String,
    val ms: Int,
    val sha256: String,
    val style: String? = null,
) {
    val lineTake: LineTake get() = LineTake(kind, words, take)
}

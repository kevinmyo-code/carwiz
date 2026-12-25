package app.otto.voice

import app.otto.voice.demo.PlaceholderClips
import kotlinx.serialization.json.Json

class FixedClips internal constructor(private val recorded: Map<ClipKind, List<Clip>>, private val sounds: Map<String, Lazy<ShortArray>>) : ClipLibrary, ClipSounds {
    override fun variants(kind: ClipKind): List<Clip> = recorded[kind] ?: PlaceholderClips.variants(kind)

    override fun pcm(clip: Clip): ShortArray = sounds[clip.id]?.value ?: PlaceholderClips.pcm(clip)

    operator fun contains(clip: Clip): Boolean = clip.id in sounds

    fun decodeAll() {
        val opening = recorded.filterKeys { it in OPENING }.values.flatten()
        (opening.mapNotNull { sounds[it.id] } + sounds.values).forEach { it.value }
    }

    companion object {
        const val FOLDER = "fixed_clips"
        const val LINES = "lines.json"
        const val MANIFEST = "manifest.json"
        private val OPENING = setOf(ClipKind.Ring, ClipKind.Intro, ClipKind.Pickup)

        fun inFolder(voice: OttoVoice, name: String): String = if (voice == OttoVoice.Standard) name else "${voice.key}/$name"

        fun lines(files: ClipFiles): FixedLines = Json.decodeFromString(files.read(LINES).decodeToString())

        fun manifest(voice: OttoVoice, files: ClipFiles): ClipManifest = Json.decodeFromString(files.read(inFolder(voice, MANIFEST)).decodeToString())

        fun load(voice: OttoVoice, files: ClipFiles, decoder: ClipDecoder, log: VoiceLog): FixedClips {
            val manifest = manifest(voice, files)
            check(manifest.rate == ReplyAudio.SAMPLE_RATE_HZ) { "fixed clips are at ${manifest.rate} Hz, the speaker plays ${ReplyAudio.SAMPLE_RATE_HZ} Hz" }
            val sounds = manifest.clips.associate { inFolder(voice, it.id) to lazy { decoded(decoder, inFolder(voice, it.file)) } }
            val recorded = manifest.clips.groupBy({ it.kind }, { Clip(inFolder(voice, it.id), it.words) })
            reportMissing(voice, lines(files), manifest, recorded.keys, log)
            return FixedClips(recorded, sounds)
        }

        private fun decoded(decoder: ClipDecoder, file: String): ShortArray =
            SpeakerRate.of(decoder.decode(file), file).also { check(it.isNotEmpty()) { "$file decoded to no audio" } }

        private fun reportMissing(voice: OttoVoice, lines: FixedLines, manifest: ClipManifest, recorded: Set<ClipKind>, log: VoiceLog) {
            val wanted = lines.clips()
            val missing = wanted - manifest.clips.map { it.lineTake }.toSet()
            if (missing.isEmpty()) return
            val fallback = wanted.map { it.kind }.distinct() - recorded
            log.write(
                "FIXED CLIPS MISSING: ${missing.size} of ${wanted.size} clips are not rendered in the ${voice.key} voice (${missing.joinToString { "${it.kind} \"${it.words}\" take ${it.take}" }}); " +
                    "${fallback.joinToString().ifEmpty { "no kind" }} falls back to the placeholder or the spoken greeting",
            )
        }
    }
}

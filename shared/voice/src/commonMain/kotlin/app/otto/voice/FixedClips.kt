package app.otto.voice

import app.otto.voice.demo.PlaceholderClips
import kotlinx.serialization.json.Json

class FixedClips private constructor(private val recorded: Map<ClipKind, List<Clip>>, private val sounds: Map<String, ShortArray>) : ClipLibrary, ClipSounds {
    override fun variants(kind: ClipKind): List<Clip> = recorded[kind] ?: PlaceholderClips.variants(kind)

    override fun pcm(clip: Clip): ShortArray = sounds[clip.id] ?: PlaceholderClips.pcm(clip)

    companion object {
        const val FOLDER = "fixed_clips"
        const val LINES = "lines.json"
        const val MANIFEST = "manifest.json"
        fun lines(files: ClipFiles): FixedLines = Json.decodeFromString(files.read(LINES).decodeToString())

        fun manifest(files: ClipFiles): ClipManifest = Json.decodeFromString(files.read(MANIFEST).decodeToString())

        fun load(files: ClipFiles, decoder: ClipDecoder, log: VoiceLog): FixedClips {
            val manifest = manifest(files)
            check(manifest.rate == ReplyAudio.SAMPLE_RATE_HZ) { "fixed clips are at ${manifest.rate} Hz, the speaker plays ${ReplyAudio.SAMPLE_RATE_HZ} Hz" }
            val sounds = manifest.clips.associate { clip -> clip.id to SpeakerRate.of(decoder.decode(clip.file), clip.file).also { check(it.isNotEmpty()) { "${clip.file} decoded to no audio" } } }
            val recorded = manifest.clips.groupBy({ it.kind }, { Clip(it.id, it.words) })
            reportMissing(lines(files), manifest, recorded.keys, log)
            return FixedClips(recorded, sounds)
        }

        private fun reportMissing(lines: FixedLines, manifest: ClipManifest, recorded: Set<ClipKind>, log: VoiceLog) {
            val wanted = lines.clips()
            val missing = wanted - manifest.clips.map { it.lineTake }.toSet()
            if (missing.isEmpty()) return
            val fallback = wanted.map { it.kind }.distinct() - recorded
            log.write(
                "FIXED CLIPS MISSING: ${missing.size} of ${wanted.size} clips are not rendered (${missing.joinToString { "${it.kind} \"${it.words}\" take ${it.take}" }}); " +
                    "${fallback.joinToString().ifEmpty { "no kind" }} falls back to the placeholder or the spoken greeting",
            )
        }
    }
}

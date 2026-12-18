package app.otto.voice

import app.otto.gemini.GeminiSpeechWire
import app.otto.gemini.GeminiToneStyle
import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FixedClipsAssetsTest {
    private val folder = File("src/main/assets/${FixedClips.FOLDER}")
    private val files = ClipFiles { File(folder, it).readBytes() }
    private val manifest = FixedClips.manifest(files)
    private val lines = FixedClips.lines(files)

    @Test
    fun everyClipIsTheFileItsManifestPinsAndEveryFileIsPinned() {
        for (clip in manifest.clips) {
            val sha256 = MessageDigest.getInstance("SHA-256").digest(files.read(clip.file)).joinToString("") { "%02x".format(it) }
            assertEquals(clip.sha256, sha256, clip.file)
        }
        val onDisk = folder.listFiles { file -> file.extension == "wav" }.orEmpty().map { it.name }.toSet()
        assertEquals(onDisk, manifest.clips.map { it.file }.toSet(), "a WAV the manifest does not pin, or the reverse")
        assertEquals(manifest.clips.size, manifest.clips.map { it.id }.toSet().size, "two clips share an id")
    }

    @Test
    fun theClipsAreInTheModelVoiceAndFormatThePhoneSpeaks() {
        assertEquals(GeminiSpeechWire.MODEL, manifest.model, "render the clips again for the phone's model")
        assertEquals(GeminiSpeechWire.VOICE, manifest.voice, "render the clips again for the phone's voice")
        assertEquals(ReplyAudio.SAMPLE_RATE_HZ, manifest.rate)
        for (clip in manifest.clips) {
            val pcm = MonoWav.pcm(files.read(clip.file), manifest.rate)
            assertEquals(clip.ms, (pcm.size * 1_000L / manifest.rate).toInt(), clip.file)
            val (shortest, longest) = lines.gatesMs.getValue(clip.kind)
            assertTrue(clip.ms in shortest..longest, "${clip.file} lasts ${clip.ms} ms, outside $shortest..$longest")
        }
    }

    @Test
    fun everyClipIsInTheStyleOfItsKindsTone() {
        for (clip in manifest.clips) assertEquals(GeminiToneStyle.of(lines.tones.getValue(clip.kind)), clip.style, "render ${clip.file} again in its tone's style")
    }

    @Test
    fun everyClipSaysALineOfTheLinesFileAndEachKindHasNoLineOrEveryLineRendered() {
        val wanted = lines.clips().toSet()
        val rendered = manifest.clips.map { it.lineTake }
        assertEquals(emptyList(), rendered - wanted, "a clip says words that lines.json no longer has")
        for ((kind, takes) in wanted.groupBy { it.kind }) {
            val renderedTakes = rendered.filter { it.kind == kind }.toSet()
            assertTrue(renderedTakes.isEmpty() || renderedTakes == takes.toSet(), "only part of $kind is rendered: ${takes.toSet() - renderedTakes}")
        }
    }

    @Test
    fun theAppLoadsTheBundledClips() {
        val clips = FixedClips.load(files) {}
        for (kind in lines.lines.map { it.kind }.distinct()) {
            for (clip in clips.variants(kind)) assertTrue(clips.pcm(clip).isNotEmpty(), "$clip is silent")
        }
    }
}

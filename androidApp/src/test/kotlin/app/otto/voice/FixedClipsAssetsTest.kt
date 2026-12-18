package app.otto.voice

import app.otto.cartesia.SonicVoice
import app.otto.cartesia.SonicWire
import app.otto.gemini.GeminiSpeechWire
import app.otto.gemini.GeminiToneStyle
import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class GeminiClipsAssetsTest : FixedClipsAssetsTest(ClipSet.Gemini, GeminiSpeechWire.MODEL, GeminiSpeechWire.VOICE) {
    override fun style(tone: Tone): String = GeminiToneStyle.of(tone)
}

class SonicClipsAssetsTest : FixedClipsAssetsTest(ClipSet.Sonic, SonicWire.MODEL, SonicVoice.VOICE) {
    override fun style(tone: Tone): String = Json.parseToJsonElement(SonicWire.generation("clip", "words", tone)).jsonObject.getValue("generation_config").toString()
}

abstract class FixedClipsAssetsTest(private val set: ClipSet, private val model: String, private val voice: String) {
    private val folder = File("src/main/assets/${set.folder}")
    private val files = ClipFiles { File("src/main/assets/${set.path(it)}").readBytes() }
    private val manifest = FixedClips.manifest(files)
    private val lines = FixedClips.lines(files)

    abstract fun style(tone: Tone): String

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
        assertEquals(model, manifest.model, "render the ${set.folder} clips again for the phone's model")
        assertEquals(voice, manifest.voice, "render the ${set.folder} clips again for the phone's voice")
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
        for (clip in manifest.clips) assertEquals(style(lines.tones.getValue(clip.kind)), clip.style, "render ${set.folder}/${clip.file} again in its tone's style")
    }

    @Test
    fun everyClipSaysALineOfTheLinesFileAndEachKindHasNoLineOrEveryLineRendered() {
        val wanted = lines.clips().toSet()
        val rendered = manifest.clips.map { it.lineTake }
        assertEquals(emptyList(), rendered - wanted, "a clip says words that lines.json no longer has")
        for ((kind, takes) in wanted.groupBy { it.kind }) {
            val renderedTakes = rendered.filter { it.kind == kind }.toSet()
            assertTrue(renderedTakes.isEmpty() || renderedTakes == takes.toSet(), "only part of $kind is rendered in ${set.folder}: ${takes.toSet() - renderedTakes}")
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

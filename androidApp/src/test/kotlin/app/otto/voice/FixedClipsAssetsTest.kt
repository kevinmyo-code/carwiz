package app.otto.voice

import app.otto.cartesia.SonicVoice
import app.otto.cartesia.SonicWire
import java.io.File
import java.security.MessageDigest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

class FixedClipsAssetsTest {
    private val folder = File("src/main/assets/${FixedClips.FOLDER}")
    private val files = ClipFiles { folder.resolve(it).readBytes() }
    private val manifest = FixedClips.manifest(files)
    private val lines = FixedClips.lines(files)

    private fun style(tone: Tone): String = Json.parseToJsonElement(SonicWire.words("clip", "words", tone, first = true)).jsonObject.getValue("generation_config").toString()

    @Test
    fun everyClipIsTheFileItsManifestPinsAndEveryFileIsPinned() {
        for (clip in manifest.clips) {
            val sha256 = MessageDigest.getInstance("SHA-256").digest(files.read(clip.file)).joinToString("") { "%02x".format(it) }
            assertEquals(clip.sha256, sha256, clip.file)
        }
        val onDisk = folder.listFiles { file -> file.isFile && file.name !in setOf(FixedClips.LINES, FixedClips.MANIFEST) }.orEmpty().map { it.name }.toSet()
        assertEquals(onDisk, manifest.clips.map { it.file }.toSet(), "a clip file the manifest does not pin, or the reverse")
        assertEquals(manifest.clips.size, manifest.clips.map { it.id }.toSet().size, "two clips share an id")
    }

    @Test
    fun theClipsAreInTheModelVoiceAndFormatThePhoneSpeaks() {
        assertEquals(SonicWire.MODEL, manifest.model, "render the clips again for the phone's model")
        assertEquals(SonicVoice.VOICE, manifest.voice, "render the clips again for the phone's voice")
        assertEquals(ReplyAudio.SAMPLE_RATE_HZ, manifest.rate)
        for (clip in manifest.clips) {
            val bytes = files.read(clip.file)
            assertTrue(clip.file.endsWith(".m4a") && bytes.decodeToString(4, 8) == "ftyp", "${clip.file} is not an M4A")
            assertTrue("mp4a".encodeToByteArray().let { tag -> bytes.asList().windowed(tag.size).any { it == tag.asList() } }, "${clip.file} holds no AAC track")
            val (shortest, longest) = lines.gatesMs.getValue(clip.kind)
            assertTrue(clip.ms in shortest..longest, "${clip.file} lasts ${clip.ms} ms, outside $shortest..$longest")
        }
    }

    @Test
    fun everyClipIsInTheStyleOfItsKindsTone() {
        for (clip in manifest.clips) assertEquals(style(lines.tones.getValue(clip.kind)), clip.style, "render ${clip.file} again in its tone's style")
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
}

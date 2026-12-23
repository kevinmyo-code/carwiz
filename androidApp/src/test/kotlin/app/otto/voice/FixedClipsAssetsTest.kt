package app.otto.voice

import app.otto.cartesia.SonicSpeaker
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
    private val lines = FixedClips.lines(files)

    private fun everyReadyVoice(check: (OttoVoice, SonicSpeaker, ClipManifest) -> Unit) {
        for (voice in SonicSpeaker.ready) {
            assertTrue(folder.resolve(FixedClips.inFolder(voice, FixedClips.MANIFEST)).isFile, "the ${voice.key} voice has an id but no clips: render them")
            check(voice, checkNotNull(SonicSpeaker.of(voice)), FixedClips.manifest(voice, files))
        }
    }

    private fun style(speaker: SonicSpeaker, tone: Tone): String =
        Json.parseToJsonElement(SonicWire.words("clip", "words", tone, speaker, first = true)).jsonObject.getValue("generation_config").toString()

    private fun bytes(voice: OttoVoice, clip: ManifestClip): ByteArray = files.read(FixedClips.inFolder(voice, clip.file))

    @Test
    fun everyClipIsTheFileItsManifestPinsAndEveryFileIsPinned() = everyReadyVoice { voice, _, manifest ->
        for (clip in manifest.clips) {
            val sha256 = MessageDigest.getInstance("SHA-256").digest(bytes(voice, clip)).joinToString("") { "%02x".format(it) }
            assertEquals(clip.sha256, sha256, "${voice.key} ${clip.file}")
        }
        val voiceFolder = checkNotNull(folder.resolve(FixedClips.inFolder(voice, FixedClips.MANIFEST)).parentFile)
        val onDisk = voiceFolder.listFiles { file -> file.isFile && file.name !in setOf(FixedClips.LINES, FixedClips.MANIFEST) }.orEmpty().map { it.name }.toSet()
        assertEquals(onDisk, manifest.clips.map { it.file }.toSet(), "a ${voice.key} clip file the manifest does not pin, or the reverse")
        assertEquals(manifest.clips.size, manifest.clips.map { it.id }.toSet().size, "two ${voice.key} clips share an id")
    }

    @Test
    fun theClipsAreInTheModelVoiceAndFormatThePhoneSpeaks() = everyReadyVoice { voice, speaker, manifest ->
        assertEquals(SonicWire.MODEL, manifest.model, "render the ${voice.key} clips again for the phone's model")
        assertEquals(speaker.voiceId, manifest.voice, "render the ${voice.key} clips again for the phone's voice")
        assertEquals(ReplyAudio.SAMPLE_RATE_HZ, manifest.rate)
        for (clip in manifest.clips) {
            val bytes = bytes(voice, clip)
            assertTrue(clip.file.endsWith(".m4a") && bytes.decodeToString(4, 8) == "ftyp", "${voice.key} ${clip.file} is not an M4A")
            assertTrue("mp4a".encodeToByteArray().let { tag -> bytes.asList().windowed(tag.size).any { it == tag.asList() } }, "${voice.key} ${clip.file} holds no AAC track")
            val (shortest, longest) = lines.gatesMs.getValue(clip.kind)
            assertTrue(clip.ms in shortest..longest, "${voice.key} ${clip.file} lasts ${clip.ms} ms, outside $shortest..$longest")
        }
    }

    @Test
    fun everyClipIsInTheStyleOfItsKindsTone() = everyReadyVoice { voice, speaker, manifest ->
        for (clip in manifest.clips) assertEquals(style(speaker, lines.tones.getValue(clip.kind)), clip.style, "render the ${voice.key} ${clip.file} again in its tone's style")
    }

    @Test
    fun everyReadyVoiceSaysEveryLineOfTheLinesFileAndNoOther() = everyReadyVoice { voice, _, manifest ->
        val wanted = lines.clips().toSet()
        val rendered = manifest.clips.map { it.lineTake }
        assertEquals(emptyList(), rendered - wanted, "a ${voice.key} clip says words that lines.json no longer has")
        assertEquals(emptySet(), wanted - rendered.toSet(), "the ${voice.key} voice lacks clips: render them")
    }
}

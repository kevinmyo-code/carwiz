package app.otto.voice

import app.otto.voice.demo.PlaceholderClips
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FixedClipsTest {
    private val lines = """
        {"takes": {"Filler": 2, "Apology": 1}, "gates_ms": {"Filler": [120, 1300], "Apology": [800, 4500]}, "tones": {"Filler": "Advisor", "Apology": "Sorry"},
         "lines": [{"kind": "Filler", "words": "One sec."}, {"kind": "Apology", "words": "Sorry, say that again?"}]}
    """.trimIndent()

    private val fillers = """
        {"id": "filler_one_sec_0", "kind": "Filler", "words": "One sec.", "take": 0, "file": "filler_one_sec_0.m4a", "ms": 0, "sha256": ""},
        {"id": "filler_one_sec_1", "kind": "Filler", "words": "One sec.", "take": 1, "file": "filler_one_sec_1.m4a", "ms": 0, "sha256": ""}
    """.trimIndent()

    private fun manifest(clips: String, rate: Int = ReplyAudio.SAMPLE_RATE_HZ) = """{"model": "m", "voice": "v", "rate": $rate, "clips": [$clips]}"""

    private fun files(manifest: String) = ClipFiles { name ->
        when (name) {
            FixedClips.LINES -> lines.encodeToByteArray()
            FixedClips.MANIFEST -> manifest.encodeToByteArray()
            else -> throw NoSuchElementException("no file $name")
        }
    }

    private fun decoder(audio: Map<String, ShortArray> = emptyMap()) = ClipDecoder { DecodedClip(audio[it] ?: throw NoSuchElementException("no clip $it"), ReplyAudio.SAMPLE_RATE_HZ) }

    private fun load(manifest: String, audio: Map<String, ShortArray> = emptyMap(), log: VoiceLog = VoiceLog {}) = FixedClips.load(OttoVoice.Standard, files(manifest), decoder(audio), log)

    private val first = shortArrayOf(1, -2, 300)
    private val second = shortArrayOf(-4, 5)
    private val bothFillers = mapOf("filler_one_sec_0.m4a" to first, "filler_one_sec_1.m4a" to second)

    @Test
    fun aRenderedClipPlaysItsOwnSamplesUnderItsWords() {
        val clips = load(manifest(fillers), bothFillers)
        val variants = clips.variants(ClipKind.Filler)
        assertEquals(listOf(Clip("filler_one_sec_0", "One sec."), Clip("filler_one_sec_1", "One sec.")), variants)
        assertContentEquals(first, clips.pcm(variants[0]))
        assertContentEquals(second, clips.pcm(variants[1]))
    }

    @Test
    fun aKindWithNoRenderedClipPlaysThePlaceholderAndTheLogSaysSo() {
        val log = mutableListOf<String>()
        val clips = load(manifest(fillers), bothFillers, log::add)
        assertEquals(PlaceholderClips.variants(ClipKind.Apology), clips.variants(ClipKind.Apology))
        assertContentEquals(PlaceholderClips.pcm(PlaceholderClips.variants(ClipKind.Apology).single()), clips.pcm(clips.variants(ClipKind.Apology).single()))
        val line = log.single()
        assertTrue(line.startsWith("FIXED CLIPS MISSING: 1 of 3 clips"), line)
        assertTrue("Apology \"Sorry, say that again?\" take 0" in line, line)
    }

    @Test
    fun withNothingRenderedThePickupHasNoClipSoOttoSpeaksHisGreeting() {
        val log = mutableListOf<String>()
        val clips = load(manifest(""), log = log::add)
        assertEquals(emptyList(), clips.variants(ClipKind.Pickup))
        assertEquals(PlaceholderClips.variants(ClipKind.Filler), clips.variants(ClipKind.Filler))
        assertTrue(log.single().startsWith("FIXED CLIPS MISSING: 3 of 3 clips"), log.single())
    }

    @Test
    fun everyLineRenderedLogsNothing() {
        val apology = """{"id": "apology_0", "kind": "Apology", "words": "Sorry, say that again?", "take": 0, "file": "apology_0.m4a", "ms": 0, "sha256": ""}"""
        val log = mutableListOf<String>()
        load(manifest("$fillers, $apology"), bothFillers + ("apology_0.m4a" to first), log::add)
        assertEquals(emptyList(), log)
    }

    @Test
    fun aClipRenderedInAStyleLoadsAndEachKindHasItsTone() {
        val styled = fillers.replace("\"sha256\": \"\"", "\"sha256\": \"\", \"style\": \"calm\"")
        val clips = load(manifest(styled), bothFillers)
        assertEquals(listOf("filler_one_sec_0", "filler_one_sec_1"), clips.variants(ClipKind.Filler).map { it.id })
        assertEquals(mapOf(ClipKind.Filler to Tone.Advisor, ClipKind.Apology to Tone.Sorry), FixedClips.lines(files(manifest(""))).tones)
    }

    @Test
    fun anotherVoicesClipsComeFromItsOwnFolderAndShareNoIdWithTheStandardVoices() {
        val folder = ClipFiles { name -> if (name == "singaporean/${FixedClips.MANIFEST}") manifest(fillers).encodeToByteArray() else files("").read(name) }
        val singaporean = FixedClips.load(OttoVoice.Singaporean, folder, decoder(bothFillers.mapKeys { (file, _) -> "singaporean/$file" }), VoiceLog {})
        val standard = load(manifest(fillers), bothFillers)

        val variants = singaporean.variants(ClipKind.Filler)
        assertContentEquals(second, singaporean.pcm(variants[1]))
        assertEquals(standard.variants(ClipKind.Filler).map { it.words }, variants.map { it.words })
        assertEquals(emptySet(), variants.map { it.id }.toSet() intersect standard.variants(ClipKind.Filler).map { it.id }.toSet())
    }

    @Test
    fun aClipTheManifestNamesButTheAppLacksFailsTheDecode() {
        val clips = load(manifest(fillers), mapOf("filler_one_sec_0.m4a" to first))
        assertFailsWith<NoSuchElementException> { clips.decodeAll() }
    }

    @Test
    fun loadingDecodesNothingAndTheOpeningOfACallIsDecodedFirst() {
        val decoded = mutableListOf<String>()
        val ring = """{"id": "ring", "kind": "Ring", "words": "", "take": 0, "file": "ring.m4a", "ms": 0, "sha256": ""}"""
        val clips = FixedClips.load(OttoVoice.Standard, files(manifest("$fillers, $ring")), { file -> DecodedClip(first, ReplyAudio.SAMPLE_RATE_HZ).also { decoded += file } }, VoiceLog {})
        assertEquals(emptyList(), decoded)
        clips.decodeAll()
        assertEquals(listOf("ring.m4a", "filler_one_sec_0.m4a", "filler_one_sec_1.m4a"), decoded)
    }

    @Test
    fun aManifestAtAnotherRateThanTheSpeakerFailsTheLoad() {
        assertFailsWith<IllegalStateException> { load(manifest("", rate = 16_000)) }
    }

    @Test
    fun aClipThatDecodesToNoAudioFailsTheDecode() {
        val clips = load(manifest(fillers), bothFillers + ("filler_one_sec_0.m4a" to ShortArray(0)))
        assertFailsWith<IllegalStateException> { clips.decodeAll() }
    }
}

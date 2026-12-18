package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ClipSetsTest {
    private val lines = """
        {"takes": {"Filler": 1}, "gates_ms": {"Filler": [120, 1300]}, "tones": {"Filler": "Advisor"}, "lines": [{"kind": "Filler", "words": "One sec."}]}
    """.trimIndent()

    private fun manifest(voice: String) =
        """{"model": "m", "voice": "$voice", "rate": ${ReplyAudio.SAMPLE_RATE_HZ}, "clips": [{"id": "filler_$voice", "kind": "Filler", "words": "One sec.", "take": 0, "file": "filler.wav", "ms": 0, "sha256": ""}]}"""

    private val bundle = mapOf(
        "fixed_clips/lines.json" to lines,
        "fixed_clips/manifest.json" to manifest("gemini"),
        "fixed_clips_sonic/manifest.json" to manifest("sonic"),
    )
    private val samples = mapOf("fixed_clips/filler.wav" to shortArrayOf(1, 2), "fixed_clips_sonic/filler.wav" to shortArrayOf(-3))

    private fun read(path: String): ByteArray = bundle[path]?.encodeToByteArray() ?: wav(samples.getValue(path))

    @Test
    fun eachSetPlaysItsOwnClipsAndBothReadTheOneLinesFile() {
        val read = mutableListOf<String>()
        val sets = ClipSets({ set -> FixedClips.load({ name -> set.path(name).also(read::add).let(::read) }) {} }, Random(1))
        val sonic = sets.of(ClipSet.Sonic)
        val gemini = sets.of(ClipSet.Gemini)
        val sonicFiller = sonic.picker.next(ClipKind.Filler)
        val geminiFiller = gemini.picker.next(ClipKind.Filler)
        assertEquals(Clip("filler_sonic", "One sec."), sonicFiller)
        assertEquals(Clip("filler_gemini", "One sec."), geminiFiller)
        assertContentEquals(shortArrayOf(-3), sonic.sounds.pcm(sonicFiller))
        assertContentEquals(shortArrayOf(1, 2), gemini.sounds.pcm(geminiFiller))
        assertEquals(setOf("fixed_clips/lines.json"), read.filter { it.endsWith("lines.json") }.toSet())
    }

    @Test
    fun eachSetLoadsOnceAndOnlyWhenACallAsksForIt() {
        val loaded = mutableListOf<ClipSet>()
        val sets = ClipSets({ set -> loaded += set; FixedClips.load({ read(set.path(it)) }) {} }, Random(1))
        assertEquals(emptyList(), loaded)
        assertSame(sets.of(ClipSet.Sonic), sets.of(ClipSet.Sonic))
        assertEquals(listOf(ClipSet.Sonic), loaded)
    }
}

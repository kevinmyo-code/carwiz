package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class DirectBrainTest {
    @Test
    fun eachBrainReadsBackFromWhatItSaves() {
        DirectBrain.entries.forEach { assertEquals(it, DirectBrain.ofSaved(it.saved)) }
    }

    @Test
    fun aNewInstallOrAnUnknownSavedBrainIsGeminiOnVertex() {
        assertEquals(DirectBrain.GeminiOnVertex, DirectBrain.ofSaved(null))
        assertEquals(DirectBrain.GeminiOnVertex, DirectBrain.ofSaved("llama"))
    }
}

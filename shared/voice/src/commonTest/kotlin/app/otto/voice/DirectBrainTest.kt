package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class DirectBrainTest {
    @Test
    fun eachBrainReadsBackFromWhatItSaves() {
        DirectBrain.entries.forEach { assertEquals(it, DirectBrain.ofSaved(it.saved)) }
    }

    @Test
    fun aNewInstallOrAnUnknownSavedBrainIsGemmaOnBedrock() {
        assertEquals(DirectBrain.GemmaOnBedrock, DirectBrain.ofSaved(null))
        assertEquals(DirectBrain.GemmaOnBedrock, DirectBrain.ofSaved("llama"))
    }
}

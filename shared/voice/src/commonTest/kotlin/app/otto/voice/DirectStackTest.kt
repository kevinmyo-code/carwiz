package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class DirectStackTest {
    @Test
    fun eachStackReadsBackFromWhatItSaves() {
        DirectStack.entries.forEach { assertEquals(it, DirectStack.ofSaved(it.saved)) }
    }

    @Test
    fun aPickSavedBeforeAllGeminiExistedKeepsItsStack() {
        assertEquals(DirectStack.GeminiWithCartesia, DirectStack.ofSaved("vertex"))
        assertEquals(DirectStack.GemmaWithCartesia, DirectStack.ofSaved("bedrock"))
    }

    @Test
    fun aStackWithTheGeminiVoicePlaysTheCharonClipsAndACartesiaVoicePlaysTheSonicOnes() {
        assertEquals(ClipSet.Gemini, DirectStack.AllGemini.clips)
        assertEquals(ClipSet.Gemini, DirectStack.GemmaWithGeminiVoice.clips)
        assertEquals(ClipSet.Sonic, DirectStack.GeminiWithCartesia.clips)
        assertEquals(ClipSet.Sonic, DirectStack.GemmaWithCartesia.clips)
    }

    @Test
    fun eachStackIsADifferentMixOfEarsBrainAndVoice() {
        val mixes = DirectStack.entries.map { Triple(it.ears, it.brain, it.speaker) }
        assertEquals(mixes.size, mixes.toSet().size)
    }

    @Test
    fun aNewInstallOrAnUnknownSavedStackIsAllGemini() {
        assertEquals(DirectStack.AllGemini, DirectStack.ofSaved(null))
        assertEquals(DirectStack.AllGemini, DirectStack.ofSaved("llama"))
    }
}

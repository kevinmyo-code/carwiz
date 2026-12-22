package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class VoiceSettingTest {
    private class Saved(var key: String? = null) : PickedVoice {
        override fun read(): String? = key

        override fun keep(key: String) {
            this.key = key
        }
    }

    private val both = OttoVoice.entries
    private val onlyStandard = listOf(OttoVoice.Standard)

    private fun voiceOn(regions: Set<String>, saved: String? = null, ready: List<OttoVoice> = both) = VoiceSetting(Saved(saved), regions, ready).voice.value

    @Test
    fun aPhoneSetToSingaporeStartsOnTheSingaporeanVoice() {
        assertEquals(OttoVoice.Singaporean, voiceOn(setOf("SG")))
    }

    @Test
    fun aSingaporeSimIsEnoughWhateverTheLanguageAndTheCase() {
        assertEquals(OttoVoice.Singaporean, voiceOn(setOf("US", "sg")))
    }

    @Test
    fun everyOtherPhoneStartsOnTheStandardVoice() {
        for (regions in listOf(setOf("US"), setOf("MY", "my"), setOf(""), emptySet())) assertEquals(OttoVoice.Standard, voiceOn(regions), "$regions")
    }

    @Test
    fun thePickWinsOverTheRegion() {
        assertEquals(OttoVoice.Standard, voiceOn(setOf("SG"), saved = "standard"))
        assertEquals(OttoVoice.Singaporean, voiceOn(setOf("US"), saved = "singaporean"))
    }

    @Test
    fun anUnknownSavedVoiceCountsAsNoPick() {
        assertEquals(OttoVoice.Singaporean, voiceOn(setOf("SG"), saved = "martian"))
        assertEquals(OttoVoice.Standard, voiceOn(setOf("US"), saved = "martian"))
    }

    @Test
    fun aRegionWhoseVoiceIsNotReadyStartsOnTheStandardVoice() {
        assertEquals(OttoVoice.Standard, voiceOn(setOf("SG"), ready = onlyStandard))
    }

    @Test
    fun aPickThatIsNotReadyFallsBackAndComesBackOnceItIsReady() {
        val saved = Saved("singaporean")
        assertEquals(OttoVoice.Standard, VoiceSetting(saved, setOf("US"), onlyStandard).voice.value)
        assertEquals(OttoVoice.Singaporean, VoiceSetting(saved, setOf("US"), both).voice.value)
    }

    @Test
    fun choosingAVoiceChangesItAtOnceAndSurvivesARestart() {
        val saved = Saved()
        val setting = VoiceSetting(saved, setOf("SG"), both)
        setting.choose(OttoVoice.Standard)
        assertEquals(OttoVoice.Standard, setting.voice.value)
        assertEquals(OttoVoice.Standard, VoiceSetting(saved, setOf("SG"), both).voice.value)
    }

    @Test
    fun choosingAVoiceThatIsNotReadyFailsAndSavesNothing() {
        val saved = Saved()
        val setting = VoiceSetting(saved, setOf("US"), onlyStandard)
        assertFailsWith<IllegalArgumentException> { setting.choose(OttoVoice.Singaporean) }
        assertEquals(null, saved.key)
        assertEquals(OttoVoice.Standard, setting.voice.value)
    }

    @Test
    fun settingsOffersTheVoicesOnlyWhenThereIsAChoice() {
        assertEquals(emptyList(), VoiceSetting(Saved(), setOf("SG"), onlyStandard).offered)
        assertEquals(both, VoiceSetting(Saved(), setOf("US"), both).offered)
    }
}

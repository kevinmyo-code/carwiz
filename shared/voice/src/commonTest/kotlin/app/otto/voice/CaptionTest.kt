package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds

class CaptionTest {
    @Test
    fun theCaptionShowsOnlyTheNewestSentence() {
        assertEquals("Your car has one code stored.", Caption.newestSentence("Give me a second. Your car has one code stored."))
    }

    @Test
    fun aSentenceStillBeingSpokenIsTheNewest() {
        assertEquals("It points to the", Caption.newestSentence("One code. It points to the"))
    }

    @Test
    fun trailingSpaceAfterTheLastSentenceIsIgnored() {
        assertEquals("Is that right?", Caption.newestSentence("You said the light came on. Is that right?  "))
    }

    @Test
    fun ottosLineHoldsLongerThanTheUsersLine() {
        assertEquals(3_600.milliseconds, Caption.holds(TranscriptLine.Who.Otto))
        assertEquals(2_400.milliseconds, Caption.holds(TranscriptLine.Who.User))
    }
}

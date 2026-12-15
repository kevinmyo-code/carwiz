package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertEquals

class CodeMentionTest {
    private val catalyst = CarCode("P0420", "Catalyst efficiency below threshold, bank 1")

    @Test
    fun aReplyThatNamesACodeInTheScanNamesThatCode() {
        assertEquals(listOf(catalyst), CodeMention.named("Your GTI has P0420 stored, so the catalyst is working less well.", gtiWithACatalystCode))
    }

    @Test
    fun aCodeThatIsNotInTheScanNamesNothing() {
        assertEquals(emptyList(), CodeMention.named("P0300 would mean a misfire, but your car doesn't have it.", gtiWithACatalystCode))
    }

    @Test
    fun aCodeSpelledOutAsSpokenWordsIsTheSameCode() {
        assertEquals(listOf(catalyst), CodeMention.named("The code is P zero four two zero.", gtiWithACatalystCode))
        assertEquals(listOf(catalyst), CodeMention.named("It's p-oh-four-two-oh.", gtiWithACatalystCode))
        assertEquals(listOf(catalyst), CodeMention.named("It's P 0 4 2 0.", gtiWithACatalystCode))
    }

    @Test
    fun aGuestCarNamesNoCodeFromTheGarageScan() {
        assertEquals(emptyList(), CodeMention.named("Your friend's car might show P0420.", CarSnapshot.Guest(GuestCar.NoDetails)))
    }

    @Test
    fun smallTalkNamesNoCode() {
        assertEquals(emptyList(), CodeMention.named("You're welcome! Call me any time, and drive safe.", gtiWithACatalystCode))
    }

    @Test
    fun eachCodeIsNamedOnceInTheOrderItIsSaid() {
        val misfire = CarCode("P0300", "Random misfire")
        val car = gtiWithACatalystCode.copy(codes = listOf(catalyst, misfire))
        assertEquals(listOf(misfire, catalyst), CodeMention.named("P0300 first, then P0420, and P0300 again.", car))
    }
}

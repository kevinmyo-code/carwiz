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

    @Test
    fun aCodeSaidWithTensIsTheSameCode() {
        assertEquals(listOf(catalyst), CodeMention.named("That's P zero four twenty.", gtiWithACatalystCode))
        val lean = CarCode("P0171", "System too lean, bank 1")
        assertEquals(listOf(lean), CodeMention.named("You have P zero one seventy one.", gtiWithACatalystCode.copy(codes = listOf(lean))))
    }

    @Test
    fun theLetterOIsReadAsZero() {
        assertEquals(listOf(catalyst), CodeMention.named("Look for P-O-4-2-0.", gtiWithACatalystCode))
    }

    @Test
    fun aPluralCodeIsTheSameCode() {
        assertEquals(listOf(catalyst), CodeMention.named("P0420s are common on older cars.", gtiWithACatalystCode))
    }

    @Test
    fun spokenNumbersThatDoNotMakeAFiveCharacterCodeNameNothing() {
        assertEquals(emptyList(), CodeMention.named("P four twenty is not a code.", gtiWithACatalystCode))
        assertEquals(emptyList(), CodeMention.named("P zero four twenty one is a different code.", gtiWithACatalystCode))
        assertEquals(emptyList(), CodeMention.named("P04200 is too long.", gtiWithACatalystCode))
        assertEquals(emptyList(), CodeMention.named("P four twenty, as I said.", gtiWithACatalystCode.copy(codes = listOf(CarCode("P420A", "Made up for the test")))))
    }

    @Test
    fun digitsNeverJoinAcrossPunctuation() {
        val nextCode = CarCode("P0421", "Warm up catalyst efficiency below threshold, bank 1")
        assertEquals(emptyList(), CodeMention.named("That's P zero four twenty. One likely cause is the catalyst.", gtiWithACatalystCode.copy(codes = listOf(nextCode))))
        val evap = listOf(CarCode("P0440", "Evaporative emission system"), CarCode("P0442", "Evaporative emission system leak, small"))
        assertEquals(emptyList(), CodeMention.named("Look for P zero four forty. Two things can cause it.", gtiWithACatalystCode.copy(codes = evap.drop(1))))
        assertEquals(emptyList(), CodeMention.named("P 0 4, 2 0 is not how I would say it.", gtiWithACatalystCode))
    }
}

package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AiConsentTest {
    @Test
    fun someoneWhoNeverAgreedIsAsked() {
        assertFalse(AiConsent.agreed(AiConsent.NEVER))
    }

    @Test
    fun agreeingToTheCurrentWordsIsEnough() {
        assertTrue(AiConsent.agreed(AiConsent.VERSION))
    }

    @Test
    fun agreeingToOlderWordsAsksAgain() {
        assertFalse(AiConsent.agreed(AiConsent.VERSION - 1))
    }

    @Test
    fun agreeingBeforeADeeperLookSentTheCallsWordsAsksAgain() {
        assertFalse(AiConsent.agreed(2))
    }

    @Test
    fun agreeingBeforeTheSheetMentionedHelpImproveOttoAsksAgain() {
        assertFalse(AiConsent.agreed(3))
    }

    @Test
    fun agreeingToNewerWordsStillCounts() {
        assertTrue(AiConsent.agreed(AiConsent.VERSION + 1))
    }
}

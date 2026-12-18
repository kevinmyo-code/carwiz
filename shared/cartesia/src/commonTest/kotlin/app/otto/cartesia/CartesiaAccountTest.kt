package app.otto.cartesia

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class CartesiaAccountTest {
    @Test
    fun aSonicGenerationThatRanOutOfCreditsIsAnAccountStop() {
        val failed = CartesiaFailed("text to speech refused: Generation stopped because this request ran out of credits. Please upgrade your subscription … or enable overages for your account.")
        assertEquals(AccountStop.CartesiaCredits, CartesiaAccount.stop(failed))
    }

    @Test
    fun anInkHandshakeRefusedWithQuotaExceededIsAnAccountStop() {
        val failed = CartesiaFailed.refused("speech to text", 402, """{"error_code":"quota_exceeded", … "title":"Model credits limit reached"}""")
        assertEquals(AccountStop.CartesiaCredits, CartesiaAccount.stop(failed))
    }

    @Test
    fun aRequestThatNeedsMoreCreditsThanAreLeftIsAnAccountStop() {
        val failed = CartesiaFailed("text to speech refused: This request requires approximately 113 credits but you have -214 remaining.")
        assertEquals(AccountStop.CartesiaCredits, CartesiaAccount.stop(failed))
    }

    @Test
    fun aPaymentRequiredStatusAloneIsAnAccountStop() {
        assertEquals(AccountStop.CartesiaCredits, CartesiaAccount.stop(CartesiaFailed.refused("speech to text", 402, "")))
    }

    @Test
    fun passingFailuresAreNotAccountStops() {
        val passing = listOf(
            CartesiaFailed.closed("speech to text", 1006),
            CartesiaFailed("text to speech refused: voice not found", 400),
            CartesiaFailed("speech to text refused: token expired", 401),
            CartesiaFailed.refused("text to speech", 500, "internal error"),
        )
        assertEquals(List(passing.size) { null }, passing.map(CartesiaAccount::stop))
    }

    @Test
    fun aCheckedAccountStopKeepsTheVendorFailureAsItsCause() {
        val failed = CartesiaFailed.refused("speech to text", 402, "")
        val checked = CartesiaAccount.checked(failed) as AccountRefused
        assertEquals(AccountStop.CartesiaCredits, checked.stop)
        assertSame(failed, checked.cause)
    }

    @Test
    fun aCheckedPassingFailureIsUnchanged() {
        val failed = CartesiaFailed.closed("text to speech", 1011)
        assertSame(failed, CartesiaAccount.checked(failed))
    }
}

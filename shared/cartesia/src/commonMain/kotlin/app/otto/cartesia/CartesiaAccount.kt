package app.otto.cartesia

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop

object CartesiaAccount {
    private const val PAYMENT_REQUIRED = 402

    private val OUT_OF_CREDITS = listOf("ran out of credits", "quota_exceeded", "credits limit reached", "credits but you have")

    fun stop(failure: CartesiaFailed): AccountStop? {
        val said = failure.message.orEmpty()
        val outOfCredits = failure.status == PAYMENT_REQUIRED || OUT_OF_CREDITS.any { said.contains(it, ignoreCase = true) }
        return AccountStop.CartesiaCredits.takeIf { outOfCredits }
    }

    fun checked(failure: Exception): Exception = (failure as? CartesiaFailed)?.let(::stop)?.let { AccountRefused(it, failure) } ?: failure
}

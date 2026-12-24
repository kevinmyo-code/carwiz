package app.otto.anthropic

import app.otto.voice.AccountStop
import app.otto.voice.ModelLinkRefused

object AnthropicAccount {
    private const val BAD_REQUEST = 400
    private const val PAYMENT_REQUIRED = 402
    private const val TOO_MANY_REQUESTS = 429

    private val SPENT = listOf("credit balance is too low", "API usage limits")
    private const val SPEND_CAP = "enforced_spend_limit_reached"

    fun stop(failure: ModelLinkRefused): AccountStop? {
        val said = failure.message.orEmpty()
        val outOfCredits = when (failure.status) {
            PAYMENT_REQUIRED -> true
            BAD_REQUEST -> SPENT.any { said.contains(it, ignoreCase = true) }
            TOO_MANY_REQUESTS -> SPEND_CAP in said
            else -> false
        }
        return AccountStop.AnthropicCredits.takeIf { outOfCredits }
    }
}

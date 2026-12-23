package app.otto.bedrock

import app.otto.voice.AccountRefused
import app.otto.voice.AccountStop
import app.otto.voice.ModelLinkRefused

object BedrockAccount {
    private const val PAYMENT_REQUIRED = 402
    private const val FORBIDDEN = 403

    private val ACCESS_DENIED = listOf("accessDeniedException")
    private val OVER_QUOTA = listOf("serviceQuotaExceededException", "service quota", "per day")

    fun stop(failure: Exception): AccountStop? {
        val status = (failure as? ModelLinkRefused)?.status
        val said = failure.message.orEmpty()
        return when {
            status == PAYMENT_REQUIRED -> AccountStop.BedrockCredits
            status == FORBIDDEN || said.mentions(ACCESS_DENIED) -> AccountStop.BedrockAccess
            said.mentions(OVER_QUOTA) -> AccountStop.BedrockQuota
            else -> null
        }
    }

    fun checked(failure: Exception): Exception = stop(failure)?.let { AccountRefused(it, failure) } ?: failure

    private fun String.mentions(words: List<String>) = words.any { contains(it, ignoreCase = true) }
}

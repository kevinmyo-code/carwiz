package app.otto.bedrock

import app.otto.voice.AccountStop
import app.otto.voice.ModelLinkRefused
import kotlin.test.Test
import kotlin.test.assertEquals

class BedrockAccountTest {
    @Test
    fun aPaymentRequiredRefusalIsOutOfCredits() {
        assertEquals(AccountStop.BedrockCredits, BedrockAccount.stop(ModelLinkRefused(402, "")))
    }

    @Test
    fun aForbiddenRefusalOrAnAccessDeniedExceptionIsNoAccess() {
        val denied = listOf(
            ModelLinkRefused(403, """{"message":"You don't have access to the model with the specified model ID."}"""),
            BedrockFailed("model refused: accessDeniedException: {\"message\":\"not authorized\"}"),
        )
        assertEquals(List(denied.size) { AccountStop.BedrockAccess }, denied.map(BedrockAccount::stop))
    }

    @Test
    fun aServiceQuotaOrADailyTokenLimitIsOverQuota() {
        val over = listOf(
            ModelLinkRefused(400, """{"message":"Your request exceeds the service quota for your account."}"""),
            ModelLinkRefused(429, """{"message":"Too many tokens per day, please wait before trying again."}"""),
            BedrockFailed("model refused: serviceQuotaExceededException: {\"message\":\"over\"}"),
        )
        assertEquals(List(over.size) { AccountStop.BedrockQuota }, over.map(BedrockAccount::stop))
    }

    @Test
    fun throttlingThatClearsAndOtherFailuresAreNotAccountStops() {
        val passing = listOf(
            ModelLinkRefused(429, """{"message":"Too many requests, please wait before trying again."}"""),
            BedrockFailed("model refused: throttlingException: {\"message\":\"Too many tokens\"}"),
            ModelLinkRefused(500, """{"message":"internal error"}"""),
            BedrockFailed("the model's stream ended before messageStop"),
        )
        assertEquals(List(passing.size) { null }, passing.map(BedrockAccount::stop))
    }
}

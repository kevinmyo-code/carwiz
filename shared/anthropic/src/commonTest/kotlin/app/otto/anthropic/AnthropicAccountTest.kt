package app.otto.anthropic

import app.otto.voice.AccountStop
import app.otto.voice.ModelAway
import app.otto.voice.ModelLinkRefused
import app.otto.voice.ModelMessage
import app.otto.voice.VoiceLog
import app.otto.voicetest.FakeModelLink
import app.otto.voicetest.asked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.TestTimeSource
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class AnthropicAccountTest {
    private suspend fun stopAfter(status: Int, body: String): AccountStop? {
        val link = FakeModelLink(emptyList()).apply { failure = ModelLinkRefused(status, body) }
        val model = AnthropicLanguageModel(link, { "token" }, TestTimeSource(), VoiceLog {})
        return assertFailsWith<ModelAway> { model.stream(asked(listOf(ModelMessage.UserSaid("Hi")))).toList() }.stop
    }

    private fun error(type: String, message: String, more: String = "") = """{"type":"error","error":{"type":"$type","message":"$message"$more},"request_id":"req_1"}"""

    @Test
    fun aPaymentProblemAnEmptyBalanceOrASpentLimitIsOutOfCredits() = runTest {
        val refusals = listOf(
            402 to error("billing_error", "Check your payment details."),
            400 to error("invalid_request_error", "Your credit balance is too low to access the Anthropic API."),
            400 to error("invalid_request_error", "You have reached your specified API usage limits. You will regain access on 2027-01-01 at 00:00 UTC."),
            400 to error("invalid_request_error", "You have reached your specified workspace API usage limits."),
            429 to error("rate_limit_error", "You have reached your API usage limits.", ""","details":{"error_code":"enforced_spend_limit_reached"}"""),
        )

        for ((status, body) in refusals) assertEquals(AccountStop.AnthropicCredits, stopAfter(status, body), body)
    }

    @Test
    fun aBadRequestARateLimitAndOtherRefusalsAreNotAccountStops() = runTest {
        val refusals = listOf(
            400 to error("invalid_request_error", "messages: at least one message is required"),
            401 to error("authentication_error", "invalid bearer token"),
            403 to error("permission_error", "This token may not use that model."),
            429 to error("rate_limit_error", "This request would exceed your organization's rate limit."),
            529 to error("overloaded_error", "Overloaded"),
        )

        for ((status, body) in refusals) assertEquals(null, stopAfter(status, body), body)
    }
}

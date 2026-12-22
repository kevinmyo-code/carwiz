package app.otto.backend

import app.otto.voice.VehicleKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

class BackendPushRegistrationsTest {
    private val http = FakeHttp()
    private val token = InstallToken(MemoryTokenStore("install-token"), registrations()) { error("no registration in this test") }
    private val push = BackendPushRegistrations(http, token, "https://otto.test/", appVersion = "0.6.0", Platform.Iphone)
    private val signup = PushSignup("fcm-1", "America/Chicago", recallAlerts = true, listOf(VehicleKey("Ford", "F-150", 2015)))

    @Test
    fun aSignupPutsTheTokenSettingsAndCarsWithTheInstallToken() = runTest {
        http.answer(204)

        assertEquals(PushSent.Stored, push.register(signup))
        val sent = http.sent.single()
        assertEquals(HttpMethod.Put to "https://otto.test/push_registration", sent.method to sent.url)
        assertEquals("Bearer install-token", sent.headers["Authorization"])
        val expected = Json.parseToJsonElement(
            """
            {"token":"fcm-1","platform":"ios","time_zone":"America/Chicago","app_version":"0.6.0","recall_alerts":true,
             "cars":[{"make":"Ford","model":"F-150","model_year":2015}]}
            """,
        )
        assertEquals(expected, Json.parseToJsonElement(checkNotNull(sent.json)))
    }

    @Test
    fun onlyTheFirstTenCarsAreSent() = runTest {
        http.answer(204)

        push.register(signup.copy(cars = (2001..2012).map { VehicleKey("Ford", "F-150", it) }))

        assertEquals(10, ((Json.parseToJsonElement(checkNotNull(http.sent.single().json)) as JsonObject).getValue("cars") as JsonArray).size)
    }

    @Test
    fun aBadBodyIsRefusedAndAnythingElseFails() = runTest {
        listOf(400 to PushSent.Refused("http_400"), 503 to PushSent.Failed("http_503"), 401 to PushSent.Failed("http_401")).forEach { (status, expected) ->
            http.answer(status)
            assertEquals(expected, push.register(signup), "$status")
        }
        http.unreachable = true
        assertIs<PushSent.Failed>(push.register(signup))
    }
}

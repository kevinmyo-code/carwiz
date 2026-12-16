package app.otto.backend

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest

class InstallBearerTest {
    private val server = MockWebServer().apply { start() }
    private val store = MemoryTokenStore("saved-token")

    @AfterTest
    fun stop() = server.shutdown()

    private fun client(token: InstallToken) = OkHttpClient.Builder().addInterceptor(InstallBearer(token)).build()

    private fun call(token: InstallToken) = client(token).newCall(Request.Builder().url(server.url("/install")).build()).execute().use { it.code }

    @Test
    fun eachRequestCarriesTheInstallToken() {
        server.enqueue(MockResponse())
        call(InstallToken(store) { error("no registration expected") })
        assertEquals("Bearer saved-token", checkNotNull(server.takeRequest(5, TimeUnit.SECONDS)).getHeader("Authorization"))
    }

    @Test
    fun aRefusedTokenIsForgottenSoTheNextCallRegistersAgain() {
        server.enqueue(MockResponse().setResponseCode(401))
        assertEquals(401, call(InstallToken(store) { "new-token" }))
        assertNull(store.token)
    }

    @Test
    fun aRefusalThatArrivesAfterANewRegistrationKeepsTheNewToken() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                store.token = "fresh-token"
                return MockResponse().setResponseCode(401)
            }
        }
        assertEquals(401, call(InstallToken(store) { error("no registration expected") }))
        assertEquals("fresh-token", store.token)
    }

    @Test
    fun aTokenThatCannotBeReadFailsTheCallAsAnIoError() {
        val broken = InstallToken(object : TokenStore {
            override fun read(): String = throw IllegalStateException("keystore unavailable")

            override fun write(token: String) = Unit

            override fun clear() = Unit
        }) { "unused" }
        assertFailsWith<IOException> { call(broken) }
        assertEquals(0, server.requestCount)
    }
}

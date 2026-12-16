package app.otto.gemini

import app.otto.backend.BackendRegistration
import app.otto.backend.InstallBearer
import app.otto.backend.InstallToken
import app.otto.backend.MemoryTokenStore
import app.otto.backend.OkHttpCalls
import app.otto.voice.VoiceLog
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer

class ViaBackendCallTest {
    private val backend = MockWebServer().apply { start() }
    private val plain = OkHttpClient()
    private val token = InstallToken(MemoryTokenStore(), BackendRegistration(OkHttpCalls(plain), backend.url("/").toString()))
    private val stream = OkHttpGeminiStream(
        plain.newBuilder().addInterceptor(InstallBearer(token)).build(),
        GeminiRoute.ViaBackend(backend.url("/").toString()),
        VoiceLog {},
    )

    @AfterTest
    fun stop() = backend.shutdown()

    @Test
    fun theFirstCallRegistersTheInstallThenEveryCallCarriesItsToken() = runBlocking {
        backend.enqueue(MockResponse().setResponseCode(201).setBody("""{"install_id": "abc", "token": "fresh-token"}"""))
        repeat(2) { backend.enqueue(MockResponse().setBody("data: {\"n\": 1}\n\n")) }
        stream.startTurn(GeminiTurn("call-1"))
        repeat(2) { stream.events(GeminiTextRequest.MODEL, JsonObject(emptyMap())).toList() }
        val (registration, first, second) = List(3) { checkNotNull(backend.takeRequest(5, TimeUnit.SECONDS)) }
        assertEquals("/installs", registration.path)
        assertEquals(null, registration.getHeader("Authorization"))
        listOf(first, second).forEach {
            assertEquals("/gemini/v1beta/models/${GeminiTextRequest.MODEL}:streamGenerateContent?alt=sse", it.path)
            assertEquals("Bearer fresh-token", it.getHeader("Authorization"))
            assertEquals("call-1", it.getHeader(GeminiRoute.TURN_HEADER))
        }
    }
}

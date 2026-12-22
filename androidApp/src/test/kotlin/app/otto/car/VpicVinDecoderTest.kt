package app.otto.car

import app.otto.backend.OkHttpCalls
import app.otto.garage.LookupProblem
import app.otto.garage.VinDecode
import app.otto.model.Vin
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class VpicVinDecoderTest {
    private val server = MockWebServer().apply { start() }
    private val decoder = VpicVinDecoder(OkHttpCalls(OkHttpClient()), server.url("/DecodeVinValues/").toString())
    private val vin = Vin.parse("1HGCM82633A004352")!!

    @AfterTest
    fun stop() = server.shutdown()

    @Test
    fun theDecoderAsksForTheVinAndReadsTheAnswer() = runTest {
        server.enqueue(MockResponse().setBody("""{"Results":[{"Make":"HONDA","Model":"Accord","ModelYear":"2003"}]}"""))
        assertEquals("Honda", (decoder.decode(vin) as VinDecode.Decoded).details.make)
        val request = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("/DecodeVinValues/1HGCM82633A004352?format=json", request.path)
    }

    @Test
    fun anErrorStatusIsABadAnswer() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        assertEquals(VinDecode.Failed(LookupProblem.BadAnswer), decoder.decode(vin))
    }

    @Test
    fun noConnectionIsUnreachable() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertEquals(VinDecode.Failed(LookupProblem.Unreachable), decoder.decode(vin))
    }

    @Test
    fun aLookupThatIsGivenUpOnStopsWaitingForAServerThatNeverAnswers() = runBlocking {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        val waited = measureTime { assertNull(withTimeoutOrNull(200.milliseconds) { decoder.decode(vin) }) }
        assertTrue(waited < 5.seconds, "$waited")
    }
}

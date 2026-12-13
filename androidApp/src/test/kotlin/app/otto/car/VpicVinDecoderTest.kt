package app.otto.car

import app.otto.garage.DecodeWarning
import app.otto.garage.LookupProblem
import app.otto.garage.VinDecode
import app.otto.model.CarDetails
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Vin
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy

class VpicVinDecoderTest {
    private val server = MockWebServer().apply { start() }
    private val decoder = VpicVinDecoder(OkHttpClient(), server.url("/DecodeVinValues/").toString())
    private val vin = Vin.parse("1HGCM82633A004352")!!

    @AfterTest
    fun stop() = server.shutdown()

    private fun answer(fixture: String) {
        val body = checkNotNull(javaClass.getResource("/vpic/$fixture.json")).readText()
        server.enqueue(MockResponse().setBody(body))
    }

    @Test
    fun aCleanDecodeGivesEveryDetail() = runTest {
        answer("accord")
        assertEquals(VinDecode.Decoded(CarDetails("HONDA", "Accord", 2003, Engine.Combustion(3.0, 6), Fuel.Gasoline), warnings = emptySet()), decoder.decode(vin))
        val request = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("/DecodeVinValues/1HGCM82633A004352?format=json", request.path)
    }

    @Test
    fun aBatteryCarHasAnElectricMotorAndAWrongCheckDigitIsKept() = runTest {
        answer("model3")
        assertEquals(VinDecode.Decoded(CarDetails("TESLA", "Model 3", 2019, Engine.ElectricMotor, Fuel.Electric), warnings = setOf(DecodeWarning.CheckDigitWrong)), decoder.decode(vin))
    }

    @Test
    fun aHybridKeepsItsCombustionEngine() = runTest {
        answer("prius")
        assertEquals(VinDecode.Decoded(CarDetails("TOYOTA", "Prius", 2010, Engine.Combustion(1.8, 4), Fuel.Hybrid), warnings = setOf(DecodeWarning.CheckDigitWrong)), decoder.decode(vin))
    }

    @Test
    fun aPartialDecodeLeavesTheBlanksUnknown() = runTest {
        answer("golf")
        assertEquals(VinDecode.Decoded(CarDetails("VOLKSWAGEN", null, 1999, null, null), warnings = setOf(DecodeWarning.CheckDigitWrong)), decoder.decode(vin))
    }

    @Test
    fun errorCodeElevenWarnsThatTheModelYearMayBeWrong() = runTest {
        server.enqueue(MockResponse().setBody("""{"Results":[{"Make":"FORD","Model":"Focus","ModelYear":"2012","ErrorCode":"11"}]}"""))
        assertEquals(setOf(DecodeWarning.ModelYearWrong), (decoder.decode(vin) as VinDecode.Decoded).warnings)
    }

    @Test
    fun aWrongCheckDigitAndAWrongModelYearAreBothKept() = runTest {
        server.enqueue(MockResponse().setBody("""{"Results":[{"Make":"FORD","Model":"Focus","ModelYear":"2012","ErrorCode":"1, 11"}]}"""))
        assertEquals(setOf(DecodeWarning.CheckDigitWrong, DecodeWarning.ModelYearWrong), (decoder.decode(vin) as VinDecode.Decoded).warnings)
    }

    @Test
    fun aVinWithNoMakeModelOrYearIsUnknown() = runTest {
        answer("unknown")
        assertEquals(VinDecode.UnknownVin, decoder.decode(vin))
    }

    @Test
    fun aFuelTheAppDoesNotKnowIsLeftUnknownNotGuessed() = runTest {
        server.enqueue(MockResponse().setBody("""{"Results":[{"Make":"FORD","Model":"Model T","ModelYear":"1981","FuelTypePrimary":"Neat Ethanol (E100)"}]}"""))
        assertEquals(VinDecode.Decoded(CarDetails("FORD", "Model T", 1981, null, null), warnings = emptySet()), decoder.decode(vin))
    }

    @Test
    fun anErrorStatusOrAnUnreadableBodyIsABadAnswer() = runTest {
        listOf(
            MockResponse().setResponseCode(503),
            MockResponse().setBody("<html>"),
            MockResponse().setBody("""{"Results":[]}"""),
        ).forEach { reply ->
            server.enqueue(reply)
            assertEquals(VinDecode.Failed(LookupProblem.BadAnswer), decoder.decode(vin))
        }
    }

    @Test
    fun noConnectionIsUnreachable() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        assertEquals(VinDecode.Failed(LookupProblem.Unreachable), decoder.decode(vin))
    }
}

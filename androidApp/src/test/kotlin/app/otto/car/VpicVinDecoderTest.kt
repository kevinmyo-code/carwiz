package app.otto.car

import app.otto.garage.LookupProblem
import app.otto.garage.VinDecode
import app.otto.model.BodyStyle
import app.otto.model.Build
import app.otto.model.CarDetails
import app.otto.model.DecodeWarning
import app.otto.model.Drive
import app.otto.model.Engine
import app.otto.model.Fuel
import app.otto.model.Gearbox
import app.otto.model.Induction
import app.otto.model.Transmission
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
        val build = Build(trim = "EX-V6", body = BodyStyle.Coupe, transmission = Transmission(Gearbox.Automatic, 5))
        val details = CarDetails("Honda", "Accord", 2003, Engine.Combustion(3.0, 6, code = "J30A4"), Fuel.Gasoline, build)
        assertEquals(VinDecode.Decoded(details, warnings = emptySet()), decoder.decode(vin))
        val request = checkNotNull(server.takeRequest(5, TimeUnit.SECONDS))
        assertEquals("/DecodeVinValues/1HGCM82633A004352?format=json", request.path)
    }

    @Test
    fun aBatteryCarHasAnElectricMotorAndAWrongCheckDigitIsKept() = runTest {
        answer("model3")
        assertEquals(VinDecode.Decoded(CarDetails("Tesla", "Model 3", 2019, Engine.ElectricMotor, Fuel.Electric, Build(body = BodyStyle.Sedan, transmission = Transmission(Gearbox.Automatic, 1))), warnings = setOf(DecodeWarning.CheckDigitWrong)), decoder.decode(vin))
    }

    @Test
    fun aHybridKeepsItsCombustionEngineAndADriveThatNamesNoAxleIsLeftUnknown() = runTest {
        answer("prius")
        val details = CarDetails("Toyota", "Prius", 2010, Engine.Combustion(1.8, 4, code = "2ZR-FXE+3JM"), Fuel.Hybrid, Build(series = "ZVW30L", body = BodyStyle.Hatchback))
        assertEquals(VinDecode.Decoded(details, warnings = setOf(DecodeWarning.CheckDigitWrong)), decoder.decode(vin))
    }

    @Test
    fun aPartialDecodeLeavesTheBlanksUnknown() = runTest {
        answer("golf")
        assertEquals(VinDecode.Decoded(CarDetails("Volkswagen", null, 1999, null, null), warnings = setOf(DecodeWarning.CheckDigitWrong)), decoder.decode(vin))
    }

    @Test
    fun aTurboEngineWithAManualGearboxAndAllWheelDriveIsKept() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"Results":[{"Make":"SUBARU","Model":"WRX","ModelYear":"2015","DisplacementL":"2.0","EngineCylinders":"4","EngineModel":"FA20DIT",""" +
                    """"Turbo":"Yes","DriveType":"AWD/All-Wheel Drive","TransmissionStyle":"Manual/Standard","TransmissionSpeeds":"6",""" +
                    """"Trim":"Premium","BodyClass":"Sedan/Saloon"}]}"""
            ),
        )
        val details = (decoder.decode(vin) as VinDecode.Decoded).details
        assertEquals(Engine.Combustion(2.0, 4, code = "FA20DIT", induction = Induction.Turbocharged), details.engine)
        assertEquals(Build(trim = "Premium", body = BodyStyle.Sedan, drive = Drive.AllWheel, transmission = Transmission(Gearbox.Manual, 6)), details.build)
    }

    @Test
    fun aSuperchargerNamedInTheEngineNotesIsKept() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"Results":[{"Make":"JAGUAR","Model":"F-Type","ModelYear":"2016","DisplacementL":"3.0","EngineCylinders":"6",""" +
                    """"Turbo":"No","OtherEngineInfo":"Supercharged","DriveType":"RWD/Rear-Wheel Drive"}]}"""
            ),
        )
        val details = (decoder.decode(vin) as VinDecode.Decoded).details
        assertEquals(Engine.Combustion(3.0, 6, induction = Induction.Supercharged), details.engine)
        assertEquals(Build(drive = Drive.RearWheel), details.build)
    }

    @Test
    fun blankNotApplicableAndUnfamiliarBuildValuesAreLeftUnknown() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"Results":[{"Make":"FORD","Model":"Focus","ModelYear":"2012","DisplacementL":"2.0","EngineModel":"Not Applicable","Turbo":"No",""" +
                    """"Trim":"  ","Series":"Not Applicable","BodyClass":"Hovercraft","DriveType":"6x6","TransmissionStyle":"Sequential","TransmissionSpeeds":"6"}]}"""
            ),
        )
        val details = (decoder.decode(vin) as VinDecode.Decoded).details
        assertEquals(Engine.Combustion(2.0, null), details.engine)
        assertEquals(Build.None, details.build)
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
    fun theMakeIsSpelledAsTheBrandWritesItAndTheModelIsKeptAsGiven() = runTest {
        val spelled = listOf("FORD" to "F-150", "BMW" to "M3", "GMC" to "Sierra 1500", "TOYOTA" to "RAV4", "MERCEDES-BENZ" to "C-Class", "LAND ROVER" to "Range Rover", "MCLAREN" to "720S", "MINI" to "Cooper")
            .map { (make, model) ->
                server.enqueue(MockResponse().setBody("""{"Results":[{"Make":"$make","Model":"$model","ModelYear":"2020"}]}"""))
                (decoder.decode(vin) as VinDecode.Decoded).details.let { "${it.make} ${it.model}" }
            }
        assertEquals(
            listOf("Ford F-150", "BMW M3", "GMC Sierra 1500", "Toyota RAV4", "Mercedes-Benz C-Class", "Land Rover Range Rover", "McLaren 720S", "MINI Cooper"),
            spelled,
        )
    }

    @Test
    fun aMakeThatIsNotAllCapsIsKeptAsGiven() = runTest {
        server.enqueue(MockResponse().setBody("""{"Results":[{"Make":"smart","Model":"fortwo","ModelYear":"2015"}]}"""))
        assertEquals("smart", (decoder.decode(vin) as VinDecode.Decoded).details.make)
    }

    @Test
    fun aVinWithNoMakeModelOrYearIsUnknown() = runTest {
        answer("unknown")
        assertEquals(VinDecode.UnknownVin, decoder.decode(vin))
    }

    @Test
    fun aFuelTheAppDoesNotKnowIsLeftUnknownNotGuessed() = runTest {
        server.enqueue(MockResponse().setBody("""{"Results":[{"Make":"FORD","Model":"Model T","ModelYear":"1981","FuelTypePrimary":"Neat Ethanol (E100)"}]}"""))
        assertEquals(VinDecode.Decoded(CarDetails("Ford", "Model T", 1981, null, null), warnings = emptySet()), decoder.decode(vin))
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

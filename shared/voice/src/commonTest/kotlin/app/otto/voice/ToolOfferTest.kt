package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ToolOfferTest {
    private val friendsCar = CarSnapshot.Guest(GuestCar(CarDetails.None, GuestReason.Friend))

    private val everyAdapter = listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before, obdLinkConnected)

    private val everyCar = listOf(CarSnapshot.NoCar, gtiNotSetUp, gtiWithACatalystCode, friendsCar)

    private val readsThatWaitForTheAdapter = listOf(
        OttoTool.ReadFreezeFrame,
        OttoTool.ReadMonitorTests,
        OttoTool.SummarizeLiveData,
        OttoTool.WatchDrive,
        OttoTool.ClearCodes,
    )

    private val logChanges = setOf(OttoTool.EditService, OttoTool.DeleteService)

    private val ownCarOnly = logChanges + OttoTool.SetServiceInterval + OttoTool.LinkFix

    private fun offered(car: CarSnapshot, adapter: AdapterSeen, conversation: List<ModelMessage> = emptyList()): List<OttoTool> =
        ToolOffer.of(BriefState(car, adapter, Units.UsCustomary), conversation)

    private fun called(tool: OttoTool) = ModelMessage.ToolCalled(ModelEvent.ToolCall(tool.toolName, emptyMap()))

    @Test
    fun aGarageCarWithNoAdapterConnectedIsOfferedEveryToolButTheSwitchBack() {
        listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before).forEach { adapter ->
            assertEquals(OttoTool.entries - logChanges - OttoTool.UseGarageCar - OttoTool.LinkFix, offered(gtiWithACatalystCode, adapter), adapter.toString())
        }
    }

    @Test
    fun aConnectedGarageCarIsNotOfferedTheAdapterSetupTools() {
        assertEquals(
            OttoTool.entries - logChanges - setOf(OttoTool.ConnectAdapter, OttoTool.FindObdPort, OttoTool.UseGarageCar, OttoTool.LinkFix),
            offered(gtiWithACatalystCode, obdLinkConnected),
        )
    }

    @Test
    fun aConnectedGarageCarWithNoScanIsOfferedTheConnectToolThatReadsIt() {
        assertTrue(OttoTool.ConnectAdapter in offered(gtiNotSetUp, obdLinkConnected))
    }

    @Test
    fun anAdapterPluggedIntoAnotherCarIsOfferedTheConnectToolThatAsksWhichCarItIs() {
        listOf(AdapterReads.UnknownCar, AdapterReads.GarageCar("Accord")).forEach { reads ->
            assertTrue(OttoTool.ConnectAdapter in offered(gtiWithACatalystCode, AdapterSeen.ConnectedNow("OBDLink CX", reads)), "$reads")
        }
    }

    @Test
    fun aGuestCarIsOfferedTheSwitchBackAndTheConnectToolThatReadsIt() {
        assertEquals(OttoTool.entries - ownCarOnly, offered(friendsCar, AdapterSeen.Never))
        assertEquals(OttoTool.entries - ownCarOnly - OttoTool.FindObdPort, offered(friendsCar, obdLinkConnected))
    }

    @Test
    fun readsThatWaitForTheAdapterAreOfferedInEveryState() {
        everyCar.forEach { car ->
            everyAdapter.forEach { adapter -> assertTrue(offered(car, adapter).containsAll(readsThatWaitForTheAdapter), "$car $adapter") }
        }
    }

    @Test
    fun theDriveHistoryIsOfferedInEveryStateBecauseItNeedsNoAdapter() {
        everyCar.forEach { car ->
            everyAdapter.forEach { adapter -> assertTrue(OttoTool.ReadDriveHistory in offered(car, adapter), "$car $adapter") }
        }
    }

    @Test
    fun aToolAlreadyCalledInThisCallStaysOfferedSoTheHistoryNamesNoUndeclaredTool() {
        val conversation = listOf(called(OttoTool.FindObdPort), called(OttoTool.ConnectAdapter), called(OttoTool.UseGarageCar))
        assertEquals(OttoTool.entries - logChanges - OttoTool.LinkFix, offered(gtiWithACatalystCode, obdLinkConnected, conversation))
    }

    @Test
    fun onlyAGarageCarWithAMaintenanceLogIsOfferedTheToolsThatChangeIt() {
        assertTrue(offered(gtiLogged(oilInSeptember), obdLinkConnected).containsAll(logChanges))
        everyCar.forEach { car -> assertEquals(emptyList(), offered(car, obdLinkConnected).filter { it in logChanges }, car.toString()) }
    }

    @Test
    fun onlyTheUsersOwnCarIsOfferedTheToolThatSetsAServiceInterval() {
        assertTrue(OttoTool.SetServiceInterval in offered(gtiNotSetUp, AdapterSeen.Never))
        assertTrue(OttoTool.SetServiceInterval in offered(gtiWithACatalystCode, obdLinkConnected))
        listOf(CarSnapshot.NoCar, friendsCar).forEach { car -> assertTrue(OttoTool.SetServiceInterval !in offered(car, obdLinkConnected), car.toString()) }
    }

    @Test
    fun onlyAGarageCarWithAnOpenDiagnosisIsOfferedTheToolThatLinksAFix() {
        assertTrue(OttoTool.LinkFix in offered(gtiWithAnOpenDiagnosis, obdLinkConnected))
        everyCar.forEach { car -> assertTrue(OttoTool.LinkFix !in offered(car, obdLinkConnected), car.toString()) }
    }

    @Test
    fun theBriefNamesNoToolThatIsNotOffered() {
        everyCar.forEach { car ->
            everyAdapter.forEach { adapter ->
                val state = BriefState(car, adapter, Units.UsCustomary)
                val named = OttoTool.entries.filter { it.toolName in OttoBrief.compose(state).text }
                assertEquals(emptyList(), named - ToolOffer.of(state, emptyList()).toSet(), "$car $adapter")
            }
        }
    }
}

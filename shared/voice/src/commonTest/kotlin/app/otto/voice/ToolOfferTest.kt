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

    private fun offered(car: CarSnapshot, adapter: AdapterSeen, conversation: List<ModelMessage> = emptyList()): List<OttoTool> =
        ToolOffer.of(BriefState(car, adapter, Units.UsCustomary), conversation)

    private fun called(tool: OttoTool) = ModelMessage.ToolCalled(ModelEvent.ToolCall(tool.toolName, emptyMap()))

    @Test
    fun aGarageCarWithNoAdapterConnectedIsOfferedEveryToolButTheSwitchBack() {
        listOf(AdapterSeen.Unknown, AdapterSeen.Never, AdapterSeen.Before).forEach { adapter ->
            assertEquals(OttoTool.entries - OttoTool.UseGarageCar, offered(gtiWithACatalystCode, adapter), adapter.toString())
        }
    }

    @Test
    fun aConnectedGarageCarIsNotOfferedTheAdapterSetupTools() {
        assertEquals(
            OttoTool.entries - setOf(OttoTool.ConnectAdapter, OttoTool.FindObdPort, OttoTool.UseGarageCar),
            offered(gtiWithACatalystCode, obdLinkConnected),
        )
    }

    @Test
    fun aGuestCarIsOfferedTheSwitchBackAndTheConnectToolThatReadsIt() {
        assertEquals(OttoTool.entries, offered(friendsCar, AdapterSeen.Never))
        assertEquals(OttoTool.entries - OttoTool.FindObdPort, offered(friendsCar, obdLinkConnected))
    }

    @Test
    fun readsThatWaitForTheAdapterAreOfferedInEveryState() {
        everyCar.forEach { car ->
            everyAdapter.forEach { adapter -> assertTrue(offered(car, adapter).containsAll(readsThatWaitForTheAdapter), "$car $adapter") }
        }
    }

    @Test
    fun aToolAlreadyCalledInThisCallStaysOfferedSoTheHistoryNamesNoUndeclaredTool() {
        val conversation = listOf(called(OttoTool.FindObdPort), called(OttoTool.ConnectAdapter), called(OttoTool.UseGarageCar))
        assertEquals(OttoTool.entries, offered(gtiWithACatalystCode, obdLinkConnected, conversation))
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

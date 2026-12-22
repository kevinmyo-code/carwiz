package app.otto.voice

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class AdapterLeftInGuestCarTest {
    private suspend fun toldOnTheWayBack(reads: AdapterReads): String {
        val garage = FakeCarTools(snapshot = gtiWithACatalystCode, adapter = AdapterSeen.ConnectedNow("OBDLink CX", reads))
        val tools = CallCarTools(garage, noGuestReads, { TimeZone.UTC }, start = CallCar.Guest(GuestCar.NoDetails))
        return tools.run(ModelEvent.ToolCall("use_garage_car", emptyMap()), KnownIssues(FakeVehicleKnowledge())).told
    }

    @Test
    fun switchingBackWhileTheAdapterSitsInAnotherCarNamesThatCar() = runTest {
        assertContains(toldOnTheWayBack(AdapterReads.GuestCar), "still plugged into the guest car")
        assertContains(toldOnTheWayBack(AdapterReads.GarageCar("Accord")), "plugged into another car from the garage, the Accord")
    }

    @Test
    fun switchingBackWithTheAdapterInTheUsersCarSaysNothingOfAnotherCar() = runTest {
        val told = toldOnTheWayBack(AdapterReads.ThisCar)
        assertContains(told, "This call is about the user's own car again: GTI.")
        assertFalse("adapter" in told, told)
    }
}

package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class ConnectAdapterToolTest {
    private val connect = ModelEvent.ToolCall("connect_adapter", emptyMap())

    private suspend fun answer(setup: AdapterSetup) = OttoTool.answer(connect, toolPorts(setup = setup), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told

    @Test
    fun aFirstReadNamesTheAdapterAndEachCodeItFound() = runTest {
        val codes = listOf(CarCode("P0133", "O2 sensor circuit slow response, bank 1 sensor 1"))
        assertEquals(
            "Connected to OBDLink CX, and the first read worked. Tell the user it is connected, unless it already was. Trouble codes: P0133 (O2 sensor circuit slow response, bank 1 sensor 1).",
            answer(FakeAdapterSetup(SetupResult.Connected("OBDLink CX", codes))),
        )
    }

    @Test
    fun aFirstReadThatMovedTheCallToAnotherCarNamesThatCarFirst() = runTest {
        assertEquals(
            "Connected to OBDLink CX, and the first read worked. Tell the user it is connected, unless it already was. " +
                "It is plugged into the Accord, so this call is now about the Accord. Say so first. No trouble codes are stored.",
            answer(FakeAdapterSetup(SetupResult.Connected("OBDLink CX", emptyList(), switchedTo = "Accord"))),
        )
    }

    @Test
    fun anUnnamedAdapterIsCalledTheAdapter() = runTest {
        assertTrue(answer(FakeAdapterSetup(SetupResult.Connected(null, emptyList()))).startsWith("Connected to the adapter, and the first read worked."))
    }

    @Test
    fun aCleanFirstReadSaysNoCodesAreStored() = runTest {
        assertEquals(
            "Connected to OBDLink CX, and the first read worked. Tell the user it is connected, unless it already was. No trouble codes are stored.",
            answer(FakeAdapterSetup(SetupResult.Connected("OBDLink CX", emptyList()))),
        )
    }

    @Test
    fun aReadFromACarTheGarageDoesNotKnowAsksWhoseCarItIs() = runTest {
        assertEquals(
            "The first read worked, through OBDLink CX. No trouble codes are stored. " +
                "The read is not saved on a car yet. Ask the user whose car this is, then call manage_car with name_found if it is theirs or not_mine if it is not.",
            answer(FakeAdapterSetup(SetupResult.NeedsName("OBDLink CX", emptyList()))),
        )
    }

    @Test
    fun aReadFromADifferentCarSaysWhichCarItIsAndOffersToSwitch() = runTest {
        assertEquals(
            "The adapter read a different car: its VIN says 2016 Ford F-150, so it is probably the Truck from the garage. No trouble codes are stored. " +
                "The read is not saved on a car yet. Tell the user which car it is, and ask if they want to switch to it. " +
                "If they do, call manage_car with name_found and car Truck. If they say it is the car this call is about after all, call it with name_found and that car. " +
                "If it is not theirs, call it with not_mine.",
            answer(FakeAdapterSetup(SetupResult.NeedsName("OBDLink CX", emptyList(), AdapterReads.UnknownCar("2016 Ford F-150", "Truck")))),
        )
    }

    @Test
    fun aNewCarWhoseCodesWereNotReadMatchesTheSheetOnScreenAndNeverSaysTheReadFailed() = runTest {
        val said = answer(FakeAdapterSetup(SetupResult.NeedsName(null, codes = null)))
        assertEquals(
            "The adapter read the car, but its trouble codes could not be read in this scan. " +
                "The read is not saved on a car yet. Ask the user whose car this is, then call manage_car with name_found if it is theirs or not_mine if it is not, " +
                "then call connect_adapter again to read the codes.",
            said,
        )
        assertTrue("did not work" !in said, said)
    }

    @Test
    fun aSetupStillRunningTellsOttoToSaySoAndAskAgain() = runTest {
        assertEquals(
            "Still looking for the adapter. Tell the user in a few words, then call connect_adapter again.",
            answer(FakeAdapterSetup(SetupResult.StillTrying(SetupStage.Searching))),
        )
        assertEquals(
            "Found the adapter and reading the car now. Tell the user in a few words, then call connect_adapter again.",
            answer(FakeAdapterSetup(SetupResult.StillTrying(SetupStage.Reading))),
        )
    }

    @Test
    fun aStopSaysTheAdapterIsNotConnectedAndGivesTheNextStep() = runTest {
        assertEquals(
            "The adapter is not connected. ${SetupStop.BluetoothOff.nextStep}",
            answer(FakeAdapterSetup(SetupResult.Stopped(SetupStop.BluetoothOff))),
        )
    }

    @Test
    fun noStopReadsAsAWorkingConnection() = runTest {
        SetupStop.entries.forEach { stop ->
            val said = answer(FakeAdapterSetup(SetupResult.Stopped(stop)))
            assertTrue("worked" !in said.replace("did not work", ""), "$stop: $said")
        }
    }

    @Test
    fun aStopAfterTheAdapterAnsweredSaysItIsConnectedSoTheCarFactsAgree() = runTest {
        listOf(SetupStop.CarSilent, SetupStop.NewStandard, SetupStop.CodesNotRead).forEach { stop ->
            val said = answer(FakeAdapterSetup(SetupResult.Stopped(stop)))
            assertTrue(said.startsWith("The adapter is connected, but the first read did not work."), "$stop: $said")
        }
        listOf(SetupStop.AdapterSilent, SetupStop.NoAdapterFound, SetupStop.LinkLost).forEach { stop ->
            assertTrue(answer(FakeAdapterSetup(SetupResult.Stopped(stop))).startsWith("The adapter is not connected."), "$stop")
        }
    }

    @Test
    fun aMissingPermissionHasOttoSayOnlyTapAllowAndLeaveTheRetryToTheApp() {
        val step = SetupStop.PermissionMissing.nextStep
        assertTrue("\"Tap Allow on your screen.\"" in step, step)
        assertTrue("reconnects by itself" in step, step)
        assertTrue("${OttoTool.ConnectAdapter.toolName} again" !in step, step)
        assertTrue("app settings" !in step, step)
    }

    @Test
    fun aPermissionTurnedDownForGoodIsNamedInTheAppSettingsWithoutCallingItFixed() {
        val step = SetupStop.PermissionInAndroidSettings.nextStep
        assertTrue("app settings" in step, step)
        assertTrue("Nearby devices on Android 12 and later, and location on older versions" in step, step)
        assertTrue("Do not say it is set or fixed." in step, step)
        assertTrue("reconnects by itself" in step, step)
        assertTrue("${OttoTool.ConnectAdapter.toolName} again" !in step, step)
        assertTrue("Tap Allow on your screen" !in step, step)
    }

    @Test
    fun eachStopTellsOttoWhatToDoNext() {
        assertTrue(SetupStop.entries.all { it.nextStep.isNotBlank() })
        assertEquals(SetupStop.entries.size, SetupStop.entries.map { it.nextStep }.toSet().size)
    }

    @Test
    fun noAdapterFoundTurnsAwayAPinPairedAdapterAndNamesTheListingWords() {
        val step = SetupStop.NoAdapterFound.nextStep
        listOf("PIN like 1234", "the listing says ${AdapterPicks.LISTING_WORDS}", "doesn't work with me\"").forEach { assertTrue(it in step, step) }
        assertTrue("yet" !in step, step)
    }
}

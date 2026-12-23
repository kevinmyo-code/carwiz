package app.otto.voice

import app.otto.model.CarDetails
import app.otto.model.Units
import app.otto.voicetest.FakePhoneSetup
import app.otto.voicetest.checkup
import app.otto.voicetest.healthyPhone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.TimeSource
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class TroubleshootAppToolTest {
    private val now = Instant.parse("2026-12-22T12:00:00Z")
    private val iphone = healthyPhone.copy(systemVersion = "18.2", battery = BatteryLimit.NoSuchSetting)

    private suspend fun told(trouble: String?, checkup: AppCheckup = checkup(), live: LiveState = LiveState.NoAdapter): String {
        val readings = FakeCarReadings(LiveWindow(TimeSource.Monotonic.markNow(), live, emptyList()))
        val call = ModelEvent.ToolCall("troubleshoot_app", listOfNotNull(trouble?.let { "trouble" to it }).toMap())
        return OttoTool.answer(call, toolPorts(readings = readings, checkup = checkup), Units.UsCustomary, now, TimeZone.UTC).told
    }

    private fun link(state: LinkNow, vararg breaks: LinkBreak, olderForgotten: Boolean = false) = AdapterLinkSeen(state, breaks.toList(), olderForgotten)

    private fun state(told: String) = told.substringAfter("Checked just now:\n", "").substringBefore("\nHelp for")

    @Test
    fun aDroppingAdapterOnAndroidGetsTheDropsThePhoneStateAndTheHelp() = runTest {
        val drop = LinkBreak(now - 4.minutes, LinkBreakCause.AdapterStoppedAnswering, LinkFailure.CouldNotConnect, now - 2.minutes)
        val told = told("adapter_drops", checkup(FakePhoneSetup(state = healthyPhone.copy(battery = BatteryLimit.Restricted)), link(LinkNow.Connected, drop)))
        assertEquals(
            """
            - Adapter: connected now.
            - Drops of the adapter's link since the app started or the adapter was changed: 1.
            - 4 minutes ago, the adapter stopped answering. The next try failed: the phone could not connect to the adapter. It was back after 2 minutes.
            - The app cannot tell what made the link drop. Never give a cause as certain.
            - Bluetooth permission: allowed. Bluetooth is on.
            - Battery use: restricted, so Android limits the app in the background.
            """.trimIndent(),
            state(told),
        )
        assertTrue("Help for this Android phone:" in told, told)
        assertTrue("battery settings" in told, told)
    }

    @Test
    fun anIphoneGetsItsOwnHelpAndNoBatteryLine() = runTest {
        val told = told("adapter_drops", checkup(FakePhoneSetup(PhoneKind.Iphone, iphone)))
        assertTrue("Help for this iPhone:" in told, told)
        assertTrue("app switcher" in told, told)
        assertFalse("Android" in told, told)
        assertFalse("attery" in told, told)
    }

    @Test
    fun onlyTheNewestDropsAreToldAndAFullListSaysAtLeast() = runTest {
        val drops = Array(10) { LinkBreak(now - (60 - it).seconds, LinkBreakCause.BluetoothBroke, null, null) }
        val said = state(told("adapter_drops", checkup(link = link(LinkNow.Reconnecting, *drops, olderForgotten = true))))
        assertTrue("at least 10, the newest 3 here." in said, said)
        assertEquals(listOf("51", "52", "53"), Regex("""- (\d+) seconds ago""").findAll(said).map { it.groupValues[1] }.toList())
        assertTrue("It has not come back since." in said, said)
    }

    @Test
    fun aValueThatCannotBeReadIsNotKnownAndNeverFine() = runTest {
        val unread = healthyPhone.copy(
            update = UpdateWaiting.NotKnown,
            bluetooth = PhoneAccess.NotKnown,
            bluetoothPower = BluetoothPower.NotKnown,
            notifications = PhoneAccess.NotKnown,
            microphone = PhoneAccess.NotKnown,
            battery = BatteryLimit.NotKnown,
        )
        val checkup = checkup(FakePhoneSetup(state = unread))
        val lines = AppTrouble.entries.flatMap { state(told(it.wire, checkup)).lines() }.toSet()
        val phoneLines = lines.filter { line -> listOf("Update", "Bluetooth", "Notifications", "Microphone", "Battery").any { it in line } }
        assertEquals(5, phoneLines.size, "$phoneLines")
        assertTrue(phoneLines.all { "not known" in it }, "$phoneLines")
    }

    @Test
    fun aPutOffUpdateIsToldAsReady() = runTest {
        val said = told("app_version", checkup(FakePhoneSetup(state = healthyPhone.copy(update = UpdateWaiting.Ready))))
        assertTrue("- App version 0.9.0, build 57, on Android 15." in said, said)
        assertTrue("- An update is ready and not installed yet." in said, said)
    }

    @Test
    fun aConnectedAdapterWithASilentCarSaysTheCarIsSilent() = runTest {
        val said = state(told("no_car_data", checkup(link = link(LinkNow.Connected)), LiveState.CarSilent("no answer")))
        assertEquals("- Adapter: connected now.\n- The car is not answering live data requests (no answer). The ignition may be off.", said)
    }

    @Test
    fun aTroubleWithNothingToCheckGivesOnlyHelp() = runTest {
        assertTrue(told("saved_data").startsWith("Help for this Android phone:"))
    }

    @Test
    fun aTroubleItDoesNotKnowIsTreatedAsSomethingElse() = runTest {
        assertEquals(told("something_else"), told("the screen is purple"))
        assertEquals(told("something_else"), told(null))
    }

    @Test
    fun everyTroubleHasHelpOnBothPhonesAndNeverSendsFeedbackByItself() = runTest {
        for (kind in PhoneKind.entries) for (trouble in AppTrouble.entries) {
            assertTrue(HelpSheet.lines(trouble, kind).isNotEmpty(), "$trouble $kind")
            assertTrue("Call send_feedback only when the user asks" in told(trouble.wire, checkup(FakePhoneSetup(kind))), "$trouble $kind")
        }
    }

    @Test
    fun theHelpNamesTheStepsOttoCanDoHimself() = runTest {
        val steps = mapOf(
            "adapter_drops" to "control_app with action find_adapter",
            "no_car_data" to "control_app with action open_screen and screen codes",
            "notifications" to "control_app with action set_setting, value on, and setting car_alerts, or recall_alerts",
            "call_audio" to "control_app with action speaker_on",
            "saved_data" to "control_app with action open_screen and screen home or logbook or past_calls or memory",
            "account_sync" to "control_app with action open_screen and screen settings",
        )
        for (kind in PhoneKind.entries) for ((trouble, step) in steps) {
            val told = told(trouble, checkup(FakePhoneSetup(kind)))
            assertTrue(step in told, "$kind $told")
            assertTrue("offer to do that step" in told, "$kind $told")
        }
    }

    @Test
    fun aGuestCarGetsTheSameAnswer() = runTest {
        val garage = FakeCarTools(results = mapOf("troubleshoot_app" to "the app's own answer"))
        val tools = CallCarTools(garage, noGuestReads, { TimeZone.UTC }, start = CallCar.Guest(GuestCar(CarDetails.None, GuestReason.Friend)))
        assertEquals("the app's own answer", tools.run(ModelEvent.ToolCall("troubleshoot_app", mapOf("trouble" to "app_version")), KnownIssues(FakeVehicleKnowledge())).told)
    }

    @Test
    fun theToolIsAlwaysOfferedAndConnectAdapterComesFirstOnlyWithNoAdapter() {
        for (adapter in listOf(AdapterSeen.Never, AdapterSeen.Before, obdLinkConnected)) {
            val state = BriefState(gtiWithACatalystCode, adapter, Units.UsCustomary)
            assertTrue(OttoTool.TroubleshootApp in ToolOffer.of(state, emptyList()), "$adapter")
            val section = BriefSections.all.single { it.topic == "app-trouble" }.text(state)
            assertTrue("troubleshoot_app" in section, section)
            assertEquals(adapter !is AdapterSeen.ConnectedNow, "connect_adapter" in section, section)
        }
    }
}

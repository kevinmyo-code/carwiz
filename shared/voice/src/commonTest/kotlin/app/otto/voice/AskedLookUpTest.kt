package app.otto.voice

import app.otto.model.CarDetails
import kotlin.test.Test
import kotlin.test.assertEquals

class AskedLookUpTest {
    private val friendsPacifica = CarSnapshot.Guest(GuestCar(CarDetails("Chrysler", "Pacifica", 2019, null, null), GuestReason.Friend))
    private val recalls = "look_up_known_issues"
    private val guides = "repair_guide"
    private val freezeFrame = "read_freeze_frame"
    private val monitorTests = "read_monitor_tests"
    private val fuelLeak = "check_fluid_leak fuel"
    private val brakeLeak = "check_fluid_leak brake_fluid"
    private val port = "find_obd_port"
    private val drives = "read_drive_history"

    private fun lookedUp(
        said: String,
        car: CarSnapshot = gtiWithACatalystCode,
        adapter: AdapterSeen = obdLinkConnected,
        before: List<ModelMessage> = emptyList(),
        cue: UserCue? = null,
    ): List<String> = AskedLookUp.due(cue, said, before, car, adapter).map { (listOf(it.name) + it.arguments.values).joinToString(" ") }

    private fun assertLookedUp(expected: List<String>, vararg said: String, adapter: AdapterSeen = obdLinkConnected) =
        assertEquals(said.associateWith { expected }, said.associateWith { lookedUp(it, adapter = adapter) })

    @Test
    fun aQuestionAboutRecallsOrCommonFaultsLooksUpTheKnownIssues() {
        assertLookedUp(
            listOf(recalls),
            "Are there any open recalls on my car?", "Has my GTI been recalled?", "What usually breaks on these?", "Do other owners have this problem?",
            "Tell me the common issues with this engine.", "What's a common problem with this car?",
        )
        assertLookedUp(
            emptyList(),
            "I don't recall when I bought it.", "There were two recalls and both are done.", "The other driver ran the light.", "What is a recall?",
        )
    }

    @Test
    fun aQuestionAboutDoingAJobListsTheRepairGuides() {
        assertLookedUp(
            listOf(guides),
            "How do I change the cabin filter?", "Walk me through replacing the coils.", "Can I do the front pads myself?", "Do you have a guide for the water pump?",
        )
        assertLookedUp(
            emptyList(),
            "How do I change the volume?", "I changed the oil myself on Sunday.", "How do I fix it?", "Don't walk me through replacing anything.",
        )
    }

    @Test
    fun aQuestionAboutTheMomentTheCodeSetReadsTheFreezeFrame() {
        assertLookedUp(
            listOf(freezeFrame),
            "What's in the freeze frame?", "How fast was I going when the light came on?", "What was the coolant temperature when the code set?",
        )
        assertLookedUp(
            emptyList(),
            "The light came on when I left the gas station.", "How fast can this car go?", "I sent my wife a snapshot from the road.",
        )
    }

    @Test
    fun aQuestionAboutTheCarsOwnTestsReadsTheMonitorTests() {
        assertLookedUp(
            listOf(monitorTests),
            "Which cylinder is misfiring?", "Will it pass smog?", "Are the monitors ready?", "Did the catalytic converter pass its test?",
        )
        assertLookedUp(
            emptyList(),
            "The shop said cylinder two is misfiring.", "It has four cylinders.", "Did I pass my driving test?", "Can you check the monitor on my desk?",
        )
    }

    @Test
    fun aFuelLeakOrAFuelSmellLooksUpTheFuelLeakSpots() {
        assertLookedUp(
            listOf(fuelLeak),
            "I smell gas in the cabin.", "There's fuel dripping under the car.", "Why does it reek of gasoline?",
        )
        assertLookedUp(
            emptyList(),
            "I stopped at the gas station.", "There's no gas smell.", "I smell gas in the kitchen.", "How much fuel is left?",
            "I'm running out of gas, where's the leak?",
        )
    }

    @Test
    fun aBrakeFluidLeakLooksUpTheBrakeLeakSpots() {
        assertLookedUp(
            listOf(brakeLeak),
            "My brake fluid is leaking.", "The caliper is wet.", "I keep topping off the brake fluid.",
            "My brakes are leaking.", "There's fluid leaking from my rear brakes.", "Brake fluid keeps going down, is it leaking?",
        )
        assertLookedUp(
            emptyList(),
            "My brakes squeal.", "The brakes got fixed after that leak.", "My brake light is out.", "The road was wet.",
            "My brakes squeal when it's wet.", "The brakes feel weak in wet weather.", "My brakes grind and there's coolant leaking.",
            "The brake fluid is fine but my oil is leaking.", "How often should I top off the brake fluid?",
            "Oil is leaking from near the front brakes.", "The brake lines look wet after the rain.", "Should the caliper pins be greasy?",
            "How much brake fluid do I have to add?", "What does a brake fluid leak look like?",
        )
    }

    @Test
    fun aQuestionAboutWhereToPlugInFindsThePort() {
        assertLookedUp(
            listOf(port),
            "Where do I plug this in?", "Where's the OBD port?", "I can't find the port.", "Is the port under the dash?",
            adapter = AdapterSeen.Never,
        )
        assertLookedUp(
            emptyList(),
            "Where's the USB port?", "Where do I plug in my phone?", "I plugged it in.", "Where is the dipstick?",
            adapter = AdapterSeen.Never,
        )
    }

    @Test
    fun aQuestionAboutEarlierDrivesReadsTheDriveHistory() {
        assertLookedUp(
            listOf(drives),
            "Did it run hot on the way home?", "Show me my drive history.", "Was the battery low yesterday?", "How were the fuel trims on the last drive?",
            "Look at the history and tell me if it ran hot.", "Were the trims this high a while back?",
        )
        assertLookedUp(
            emptyList(),
            "Is it running hot right now?", "It was running hot yesterday.", "Is the battery I had put in yesterday supposed to read 12 volts?", "Did you sleep last night?",
            "What's the history of this car?", "Do you have the service history?", "Can you help me with my history homework?",
        )
    }

    @Test
    fun recallsAndGuidesWaitUntilTheMakeModelAndYearAreKnown() {
        val asked = "Any recalls, and how do I change the cabin filter?"
        assertEquals(listOf(recalls, guides), lookedUp(asked))
        assertEquals(emptyList(), lookedUp(asked, car = gtiNotSetUp))
        assertEquals(emptyList(), lookedUp(asked, car = CarSnapshot.NoCar))
    }

    @Test
    fun aGuestCarHasRecallsButNoGuidesPortOrDrives() {
        val asked = "Any recalls, how do I change the cabin filter, where's the OBD port, and did it run hot on the last drive?"
        assertEquals(listOf(recalls, guides, port, drives), lookedUp(asked, adapter = AdapterSeen.Never))
        assertEquals(listOf(recalls), lookedUp(asked, car = friendsPacifica, adapter = AdapterSeen.Never))
    }

    @Test
    fun readsOfTheCarWaitForAnAdapterThatReadsThisCar() {
        val asked = "What's in the freeze frame, and which cylinder is misfiring?"
        assertEquals(listOf(freezeFrame, monitorTests), lookedUp(asked, adapter = obdLinkConnected))
        val others = listOf(AdapterSeen.Never, AdapterSeen.Before, AdapterSeen.Unknown, AdapterSeen.ConnectedNow("OBDLink CX", AdapterReads.GuestCar))
        assertEquals(others.associateWith { emptyList() }, others.associateWith { lookedUp(asked, adapter = it) })
    }

    @Test
    fun thePortIsFoundOnlyWhileNoAdapterIsConnected() {
        val asked = "Where's the OBD port?"
        assertEquals(listOf(port), lookedUp(asked, adapter = AdapterSeen.Before))
        assertEquals(listOf(port), lookedUp(asked, car = CarSnapshot.NoCar, adapter = AdapterSeen.Never))
        assertEquals(emptyList(), lookedUp(asked, adapter = obdLinkConnected))
    }

    @Test
    fun driveHistoryNeedsAnOwnCarButNoScan() {
        val asked = "Show me my drive history."
        assertEquals(listOf(drives), lookedUp(asked, car = gtiNotSetUp, adapter = AdapterSeen.Never))
        assertEquals(emptyList(), lookedUp(asked, car = CarSnapshot.NoCar))
    }

    @Test
    fun aLeakIsLookedUpForAnyCarWithNoAdapter() {
        val asked = "I smell gas and the caliper is wet."
        val cars = listOf(CarSnapshot.NoCar, gtiNotSetUp, friendsPacifica)
        assertEquals(cars.associateWith { listOf(fuelLeak, brakeLeak) }, cars.associateWith { lookedUp(asked, car = it, adapter = AdapterSeen.Never) })
    }

    @Test
    fun aToolThatRanEarlierInTheCallIsLeftToTheModel() {
        fun ran(tool: String) = listOf(ModelMessage.UserSaid("Earlier."), ModelMessage.ToolCalled(ModelEvent.ToolCall(tool, emptyMap())), ModelMessage.ToolAnswered(tool, "Answered."))
        val asked = "Any recalls, and which cylinder is misfiring?"
        assertEquals(listOf(monitorTests), lookedUp(asked, before = ran("look_up_known_issues")))
        assertEquals(listOf(recalls), lookedUp(asked, before = ran("read_monitor_tests")))
        assertEquals(listOf(recalls, monitorTests), lookedUp(asked, before = ran("code_playbook")))
        assertEquals(emptyList(), lookedUp("I smell gas and the caliper is wet.", before = ran("check_fluid_leak")))
    }

    @Test
    fun aCueThatAlreadyTellsTheModelWhatToDoLooksNothingUp() {
        val allowing = setOf(UserCue.Swearing, UserCue.CodesAsked)
        assertEquals(
            UserCue.entries.associateWith { if (it in allowing) listOf(recalls) else emptyList() },
            UserCue.entries.associateWith { lookedUp("Any recalls on this car?", cue = it) },
        )
    }

    @Test
    fun wordsAboutACarThatIsNotOnTheCallLookNothingUp() {
        val asked = "Are there any recalls on my friend's Pacifica?"
        assertEquals(emptyList(), lookedUp(asked))
        assertEquals(listOf(recalls), lookedUp(asked, car = friendsPacifica))
        assertEquals(listOf(recalls), lookedUp("My friend's had a recall, does this one have any recalls?"))
    }
}

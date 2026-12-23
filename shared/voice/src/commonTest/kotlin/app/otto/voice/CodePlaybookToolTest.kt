package app.otto.voice

import app.otto.model.Units
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class CodePlaybookToolTest {
    private val warm = TestStep.WarmUp(Amount(158.0, "°F", 0))
    private val idle = TestStep.Idle(belowRpm = 1000, seconds = 10)
    private val hold = TestStep.ParkedRev(fromRpm = 2200, toRpm = 2800, seconds = 10)
    private val steady = TestStep.Steady(fromRpm = 1500, toRpm = 3000, seconds = 20)

    private fun lean(outcome: TestRun) = PlaybookFacts(
        code = "P0171",
        meaning = "System Too Lean Bank 1",
        alsoCovers = listOf("P0174"),
        causes = listOf("a vacuum leak", "a dirty MAF sensor"),
        fix = "Find the leak first.",
        costLowUsd = 20,
        costHighUsd = 2_500,
        test = GuidedTest("fuel trims", listOf(warm, idle, hold), outcome),
    )

    private suspend fun told(arguments: Map<String, String>, playbooks: CodePlaybooks): String =
        OttoTool.answer(ModelEvent.ToolCall("code_playbook", arguments), toolPorts(playbooks = playbooks), Units.UsCustomary, Instant.DISTANT_PAST, TimeZone.UTC).told

    private suspend fun told(lookup: PlaybookLookup): String = told(mapOf("code" to "P0171"), FakeCodePlaybooks { lookup })

    @Test
    fun thePlaybookToolTakesOnlyTheCode() {
        val tool = OttoTool.named("code_playbook")
        assertEquals(listOf("code" to ParameterType.Text), tool.parameters(Units.UsCustomary).map { it.name to it.type })
        assertTrue(tool.parameters(Units.UsCustomary).single().required)
    }

    @Test
    fun aCheckedPlaybookGivesTheCausesFixCostStepsAndTheAppsVerdict() = runTest {
        val verdict = TestRun.Verdict(
            listOf(
                BankVerdict(
                    1,
                    "vacuum leak likely: lean at idle, and the lean clears at the rpm hold.",
                    listOf(NamedAmount("total fuel trim at idle", Amount(18.0, "%", 1, signed = true)), NamedAmount("total fuel trim at the rpm hold", Amount(3.0, "%", 1, signed = true))),
                ),
            ),
        )
        assertEquals(
            """
            The app's checked playbook for P0171, System Too Lean Bank 1.
            The same playbook covers P0174.
            Likely causes, most likely first:
            1. a vacuum leak
            2. a dirty MAF sensor
            Fix: Find the leak first.
            Rough US cost at a shop, parts and labor: $20 to $2,500. Say it is a rough range.
            Guided live test, fuel trims:
            1. Warm the engine until the coolant reads at least 158 °F, by driving or idling for about 10 minutes.
            2. Parked, in Park or Neutral, let the engine idle below 1000 rpm for at least 10 seconds.
            3. Parked, in Park or Neutral, with a foot on the brake, hold the engine between 2200 and 2800 rpm for at least 10 seconds.
            Result now: verdict from the live data:
            - Bank 1: vacuum leak likely: lean at idle, and the lean clears at the rpm hold. (total fuel trim at idle +18.0 %, total fuel trim at the rpm hold +3.0 %)
            How to run the test: give the user one step at a time, in plain words. Ask them to say when they are done, then call code_playbook again: the app reads the live data and gives the verdict. Rev the engine only parked, in Park or Neutral, with a foot on the brake. Run a parked car's engine only outdoors, never in a garage, even with the door open: the exhaust holds carbon monoxide, which can kill. Never ask the user to rev the engine or to look at the phone while driving; while driving, they only hold a steady speed. Use only the thresholds here and never invent others.
            The verdict comes from the app's reading of live data. Say so, and say it shows where to look, not that a part has failed.
            """.trimIndent(),
            told(PlaybookLookup.Found(lean(verdict))),
        )
    }

    @Test
    fun theMakersBulletinsForTheCarComeBeforeTheGeneralCausesWithTheirSource() = runTest {
        val bulletin = CarBulletin("Ford traced it to software.", "Ford TSB 21-2087, NHTSA manufacturer communication 10189792")
        val told = told(PlaybookLookup.Found(lean(TestRun.CannotRun("the adapter is not connected")).copy(bulletins = listOf(bulletin))))
        val expected = """
            The same playbook covers P0174.
            The maker's own bulletins and service manual for this car and code. Give these first, name the maker as the source, and for a bulletin say a dealer can check from the VIN whether this car is covered:
            - Ford traced it to software. (Ford TSB 21-2087, NHTSA manufacturer communication 10189792)
            Likely causes, most likely first:
        """.trimIndent()
        assertTrue(expected in told, told)
    }

    @Test
    fun ownerReportsComeAfterTheMakersBulletinsAndAreToldAsReportsNotFact() = runTest {
        val bulletin = CarBulletin("Ford traced it to software.", "Ford TSB 21-2087")
        val report = CarBulletin("Owners find the intake boot cracked.", "owner and mechanic reports, such as https://example.com/a")
        val told = told(PlaybookLookup.Found(lean(TestRun.CannotRun("the adapter is not connected")).copy(bulletins = listOf(bulletin), ownerReports = listOf(report))))
        val expected = """
            - Ford traced it to software. (Ford TSB 21-2087)
            What owners and mechanics commonly report for this car and code, on forums and repair sites, not from the maker. Say that is where it comes from, never as fact, and have the user run the test before buying parts. Never read the links aloud:
            - Owners find the intake boot cracked. (owner and mechanic reports, such as https://example.com/a)
            Likely causes, most likely first:
        """.trimIndent()
        assertTrue(expected in told, told)
    }

    @Test
    fun aStepNotDoneYetIsNamedByItsNumber() = runTest {
        val told = told(PlaybookLookup.Found(lean(TestRun.StepsLeft(listOf(hold)))))
        assertTrue("Result now: not done yet: the last few minutes of live data do not show step 3." in told, told)
        assertTrue("The verdict comes from" !in told, told)
    }

    @Test
    fun theSteadyStepLetsADriverJustHoldASteadySpeed() = runTest {
        val catalyst = lean(TestRun.StepsLeft(listOf(steady))).copy(test = GuidedTest("catalyst", listOf(warm, steady), TestRun.StepsLeft(listOf(steady))))
        val told = told(PlaybookLookup.Found(catalyst))
        assertTrue(
            "2. Either drive at a steady speed for about a minute, or, parked in Park or Neutral with a foot on the brake, hold the engine " +
                "between 1500 and 3000 rpm for at least 20 seconds." in told,
            told,
        )
    }

    @Test
    fun aThermostatTestAsksForADriveThenASteadyCruiseAndGivesAWholeEngineVerdict() = runTest {
        val cruise = TestStep.Cruise(Amount(31.0, "mph", 0), seconds = 60)
        val verdict = TestRun.Verdict(listOf(BankVerdict(null, "a thermostat stuck open is most likely.", listOf(NamedAmount("coolant at the end of the steady drive", Amount(145.0, "°F", 0))))))
        val thermostat = lean(verdict).copy(test = GuidedTest("thermostat", listOf(TestStep.DriveFirst(10), cruise), verdict))
        val told = told(PlaybookLookup.Found(thermostat))
        assertTrue("1. Drive for at least 10 minutes, so the engine has had time to warm up." in told, told)
        assertTrue("2. Drive at a steady speed of at least 31 mph for at least 60 seconds, on a road where that is safe." in told, told)
        assertTrue("- Whole engine: a thermostat stuck open is most likely. (coolant at the end of the steady drive 145 °F)" in told, told)
    }

    @Test
    fun aTestThatCannotRunSaysWhyAndForbidsAGuess() = runTest {
        val told = told(PlaybookLookup.Found(lean(TestRun.CannotRun("the adapter is not connected"))))
        assertTrue("Result now: the test cannot run: the adapter is not connected. Do not guess a result; give the causes and the fix." in told, told)
    }

    @Test
    fun aColdEngineAsksForAWarmUpFirst() = runTest {
        val told = told(PlaybookLookup.Found(lean(TestRun.NotWarm(Amount(113.0, "°F", 0), Amount(158.0, "°F", 0)))))
        assertTrue("Result now: not ready: the coolant reads 113 °F, and the test needs at least 158 °F. Ask the user to warm the engine up first." in told, told)
        assertTrue("If it stays that cold after 15 minutes of driving, say the test has to wait" in told, told)
    }

    @Test
    fun aCodeWithoutAPlaybookNamesItsMeaningAndSendsOttoToGeneralKnowledge() = runTest {
        assertEquals(
            "No checked playbook for P0500, Vehicle Speed Sensor A Circuit. Answer from general knowledge, and say it is general advice, not a checked playbook.",
            told(PlaybookLookup.NoPlaybook(CarCode("P0500", "Vehicle Speed Sensor A Circuit"))),
        )
    }

    @Test
    fun aCodeWithoutAPlaybookStillGivesTheCarsBulletinsAndOwnerReportsBeforeGeneralKnowledge() = runTest {
        val told = told(
            PlaybookLookup.NoPlaybook(
                CarCode("P2096", "Post Catalyst Fuel Trim System Too Lean Bank 1"),
                bulletins = listOf(CarBulletin("Mitsubishi traced it to engine computer software.", "Mitsubishi TSB-1")),
                ownerReports = listOf(CarBulletin("Owners find an exhaust leak.", "owner and mechanic reports, such as https://example.com")),
            ),
        )
        val parts = listOf(
            "No checked playbook for P2096",
            "- Mitsubishi traced it to engine computer software. (Mitsubishi TSB-1)",
            "- Owners find an exhaust leak.",
            "For anything these do not cover: Answer from general knowledge",
        )
        assertEquals(parts.map(told::indexOf).sorted(), parts.map(told::indexOf), told)
        assertTrue(parts.all { it in told }, told)
    }

    @Test
    fun aMakerCodeWithoutAPlaybookAsksOttoToIdentifyItForTheMakeAsBestKnowledge() = runTest {
        val told = told(PlaybookLookup.NoPlaybook(CarCode("P1450", "maker-specific code, in the auxiliary emission controls group", source = MeaningSource.MakerUnknown)))
        assertTrue(told.startsWith("No checked playbook for P1450, maker-specific code, in the auxiliary emission controls group. "), told)
        assertTrue("name the car's make and say what that code most likely means on it" in told, told)
        assertTrue("not a checked meaning" in told, told)
        assertTrue("a scan tool that reads maker codes, or a dealer, to confirm" in told, told)
        assertFalse("general advice" in told, told)
    }

    @Test
    fun aListedMakerCodeWithoutAPlaybookGivesItsTitleAsTheLikelyMeaningToConfirm() = runTest {
        val code = CarCode("P1450", "Inability of Evaporative Emission Control System to Bleed Fuel Tank (Ford maker code, from a public list)", source = MeaningSource.MakerList)
        assertEquals(
            "No checked playbook for P1450, Inability of Evaporative Emission Control System to Bleed Fuel Tank (Ford maker code, from a public list). " +
                "A meaning marked \"from a public list\" comes from a free public list of maker codes, not the maker's manual: give it as " +
                "the likely meaning, and suggest a dealer or a scan tool that reads maker codes to confirm.",
            told(PlaybookLookup.NoPlaybook(code)),
        )
    }

    @Test
    fun wordsThatAreNotACodeAskForTheCodeAgain() = runTest {
        assertEquals(
            "No playbook: \"the lean one\" is not a trouble code like P0171. Ask the user to read the code again, letter by letter.",
            told(PlaybookLookup.NotACode("the lean one")),
        )
    }

    @Test
    fun theToolPassesTheCodeItWasGivenAndAsksForOneWhenNoneCame() = runTest {
        val playbooks = FakeCodePlaybooks()
        told(mapOf("code" to "p0171"), playbooks)
        assertEquals(listOf("p0171"), playbooks.asked)
        assertEquals("No playbook: the code argument is missing. Call it again with the code, such as P0171.", told(emptyMap(), playbooks))
        assertEquals(listOf("p0171"), playbooks.asked)
    }
}

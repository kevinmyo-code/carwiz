package app.otto.voice

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class SetupCarryOnTest {
    private val missing = SetupResult.Stopped(SetupStop.PermissionMissing)
    private val connected = SetupResult.Connected("OBDLink CX", emptyList())
    private val allowed = ModelMessage.AppNoticed.BluetoothAllowed

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: FakeLanguageModel, retry: SetupRetry, base: CarTools = FakeCarTools()) = ModelAndTools(
        model, OwingCarTools(retry, base), KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()),
        unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC },
    )

    private suspend fun stoppedOnPermission(vararg then: SetupResult): Pair<SetupRetry, FakeAdapterSetup> {
        val setup = FakeAdapterSetup(missing, *then)
        val retry = SetupRetry(setup)
        retry.connect()
        return retry to setup
    }

    @Test
    fun theNextTurnAfterAPermissionStopCarriesTheConnectResultSoTheModelNeedsNoToolCall() = runTest {
        val (retry, setup) = stoppedOnPermission(connected)
        val model = model(listOf(ModelEvent.Text("You're connected.")))
        answerer(model, retry).answer(ModelMessage.UserSaid("Nothing popped up.")).words()
        assertEquals(
            listOf(ModelMessage.UserSaid("Nothing popped up."), ModelMessage.AppRan(SetupReport.ranByApp(connected))),
            model.asked.single().conversation,
        )
        assertEquals(2, setup.asked)
    }

    @Test
    fun theReadingsTakenAfterTheAppConnectedStillShowTheNumberTheUserAskedFor() = runTest {
        val (retry, _) = stoppedOnPermission(connected)
        val model = model(listOf(ModelEvent.Text("It's fine.")))
        val otto = answerer(model, retry, FakeCarTools(window = LiveWindow(secondsIn(10), LiveState.Sampling(emptyList()), listOf(coolant(9 to 92.0)))))
        otto.said("The coolant looked a little high.")
        otto.answer(ModelMessage.UserSaid("What is it at?")).words()
        assertTrue("- coolant temperature: 92 °C" in model.asked.single().live.text, model.asked.single().live.text)
    }

    @Test
    fun aPermissionStillMissingOnTheNextTurnGivesTheStopAgain() = runTest {
        val (retry, _) = stoppedOnPermission(missing)
        val model = model(listOf(ModelEvent.Text("Tap Allow on your screen.")))
        answerer(model, retry).answer(ModelMessage.UserSaid("Nothing popped up.")).words()
        val told = (model.asked.single().conversation.last() as ModelMessage.AppRan).text
        assertTrue(SetupStop.PermissionMissing.nextStep in told, told)
    }

    @Test
    fun anAllowCarriesTheCallOnWithOneConnectAndTheNextTurnConnectsNoMore() = runTest {
        val (retry, setup) = stoppedOnPermission(connected)
        val model = model(listOf(ModelEvent.Text("You're connected.")), listOf(ModelEvent.Text("Sure.")))
        val otto = answerer(model, retry)
        assertEquals(listOf("You're connected."), otto.answer(allowed).words())
        assertEquals(listOf(allowed, ModelMessage.AppRan(SetupReport.ranByApp(connected))), model.asked.first().conversation)
        otto.answer(ModelMessage.UserSaid("Great.")).words()
        assertEquals(ModelMessage.UserSaid("Great."), model.asked.last().conversation.last())
        assertEquals(2, setup.asked)
    }

    @Test
    fun aConnectThatTakesAWhileGetsTheCheckingLineFirst() = runTest {
        val slow = object : AdapterSetup {
            var asked = 0

            override suspend fun connect(): SetupResult {
                asked++
                if (asked > 1) delay(3_000)
                return if (asked == 1) missing else connected
            }
        }
        val retry = SetupRetry(slow).also { it.connect() }
        val model = model(listOf(ModelEvent.Text("You're connected.")))
        val said = answerer(model, retry).answer(ModelMessage.UserSaid("Nothing popped up.")).words()
        assertEquals(listOf(OttoBrief.CHECKING_THE_CAR, "\n", "You're connected."), said)
    }

    @Test
    fun aBargeInDuringTheConnectKeepsTheUsersTurnInTheHistory() = runTest {
        val slow = object : AdapterSetup {
            var asked = 0

            override suspend fun connect(): SetupResult {
                asked++
                if (asked > 1) delay(3_000)
                return if (asked == 1) missing else connected
            }
        }
        val retry = SetupRetry(slow).also { it.connect() }
        val model = model(listOf(ModelEvent.Text("You're connected.")))
        val otto = answerer(model, retry)
        val cut = launch { otto.answer(ModelMessage.UserSaid("Nothing popped up.")).words() }
        delay(1_000)
        cut.cancel()
        otto.answer(ModelMessage.UserSaid("Hello?")).words()
        assertEquals(ModelMessage.UserSaid("Nothing popped up."), model.asked.single().conversation.first())
    }

    @Test
    fun anAllowWhoseConnectAnotherTurnTookLeavesNoTraceInTheHistory() = runTest {
        val taken = object : CarTools by FakeCarTools() {
            override fun setupDue(trigger: SetupTrigger): Boolean = true

            override suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = null
        }
        val model = model(listOf(ModelEvent.Text("Sure.")))
        val otto = ModelAndTools(
            model, taken, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()),
            unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC },
        )
        assertEquals(emptyList(), otto.answer(allowed).words())
        otto.answer(ModelMessage.UserSaid("Hello?")).words()
        assertTrue(allowed !in model.asked.single().conversation, "asked ${model.asked}")
    }

    @Test
    fun anAllowWhoseConnectStopsOnThePermissionAgainOwesNoSecondAppTurn() = runTest {
        val (retry, _) = stoppedOnPermission(missing)
        val otto = answerer(model(listOf(ModelEvent.Text("Tap Allow on your screen."))), retry)
        otto.answer(allowed).words()
        assertFalse(otto.answers(allowed))
    }

    @Test
    fun anAllowWithNothingOwedSaysNothingAndAsksNoModel() = runTest {
        val model = model()
        assertEquals(emptyList(), answerer(model, SetupRetry(NoSetup)).answer(allowed).words())
        assertTrue(model.asked.isEmpty())
    }
}

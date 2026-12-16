package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class DriveAlertAnswerTest {
    private val heat = CarAlert.HotEngine(coolant = 243, limit = 239, unit = TemperatureUnit.Fahrenheit)
    private val misfire = CarAlert.NewCodes(listOf(NewCarCode(CarCode("P0301", "Cylinder 1 misfire detected"), pending = true)))
    private val silent = CarAlert.CarSilent(20.seconds)

    private fun TestScope.model(vararg rounds: List<ModelEvent>) = FakeLanguageModel(TestClock(testScheduler.timeSource), rounds.toList())

    private fun TestScope.answerer(model: FakeLanguageModel, tools: CarTools = FakeCarTools(), watch: DriveCallWatch = DriveCallWatch()) =
        ModelAndTools(model, tools, KnownIssues(FakeVehicleKnowledge()), FakeMemory(), TurnTimer(testScheduler.timeSource, RecordedMarks()), unusedConsultant, {}, SaveConfirmations(Random(1)), unusedFeedback, { TimeZone.UTC }, watch)

    @Test
    fun aDriveTurnIsOneRoundWithNoToolsThatStartsWithTheDriveRule() = runTest {
        val model = model(listOf(ModelEvent.Text("Your engine's running hot.")))
        val said = answerer(model).answer(ModelMessage.AppNoticed.Drive(listOf(heat))).words()
        assertEquals(listOf("Your engine's running hot."), said)
        val asked = model.asked.single()
        assertFalse(asked.toolsAllowed)
        val text = (asked.conversation.last() as ModelMessage.AppNoticed).text
        assertTrue(text.startsWith(DriveNotice.RULE), text)
        assertTrue("Coolant is 243 °F, above the 239 °F limit." in text, text)
    }

    @Test
    fun overheatingRaisedEarlierIsToldAsEarlier() {
        val text = ModelMessage.AppNoticed.Drive(listOf(heat.copy(earlier = true))).text
        assertTrue("Earlier on this drive, coolant hit 243 °F, above the 239 °F limit. Lead with this, and say it was earlier." in text, text)
        assertFalse("Coolant is" in text, text)
    }

    @Test
    fun aDriveTurnIsAnsweredWithNoSetupOwedWhileTheAllowIsNot() = runTest {
        val answerer = answerer(model(listOf(ModelEvent.Text("Hot."))))
        assertTrue(answerer.answers(ModelMessage.AppNoticed.Drive(listOf(heat))))
        assertFalse(answerer.answers(ModelMessage.AppNoticed.BluetoothAllowed))
    }

    @Test
    fun theDriveTextLeadsWithOverheatingWhateverTheOrder() {
        val text = ModelMessage.AppNoticed.Drive(listOf(silent, misfire, heat)).text
        val order = listOf("Coolant is", "New pending code P0301", "stopped answering").map { text.indexOf(it) }
        assertTrue(order.all { it > 0 } && order == order.sorted(), text)
    }

    @Test
    fun watchDriveIsAnsweredByTheCallsWatchNotByTheCar() = runTest {
        val watchOn = ModelEvent.ToolCall(OttoTool.WatchDrive.toolName, mapOf(DriveCallWatch.ARGUMENT to DriveCallWatch.ON))
        val model = model(listOf(watchOn), listOf(ModelEvent.Text("I'll keep an eye on it.")))
        val tools = FakeCarTools()
        val watch = DriveCallWatch()
        answerer(model, tools, watch).answer(ModelMessage.UserSaid("Keep an eye on it while I drive.")).words()
        assertEquals(emptyList(), tools.ran)
        assertTrue(watch.speaks(misfire))
        val answered = model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().single()
        assertTrue(answered.result.startsWith("Watching the drive"), answered.result)
    }

    @Test
    fun theWatchSpeaksOverheatingAlwaysAndTheRestOnlyWhileOn() {
        val watch = DriveCallWatch()
        assertTrue(watch.speaks(heat))
        assertFalse(watch.speaks(misfire))
        watch.answer(mapOf(DriveCallWatch.ARGUMENT to DriveCallWatch.ON))
        assertTrue(watch.speaks(silent))
        watch.answer(mapOf(DriveCallWatch.ARGUMENT to DriveCallWatch.OFF))
        assertFalse(watch.speaks(silent))
        assertTrue(watch.speaks(heat))
    }
}

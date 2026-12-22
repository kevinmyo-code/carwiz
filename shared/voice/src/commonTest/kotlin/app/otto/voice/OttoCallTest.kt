package app.otto.voice

import app.otto.voice.TranscriptLine.Who
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class OttoCallTest {
    @Test
    fun speechToTextListensForTheCarAndItsCodes() = runTest {
        val parts = OttoCallParts(this, AudioMode.ChatOnly, car = gtiWithACatalystCode)

        val words = parts.speechToText.listeningFor().words

        assertTrue(listOf("VOLKSWAGEN", "Golf GTI", "P0420").all { it in words }, words.toString())
    }

    @Test
    fun aChatOnlyCallAnswersATypedQuestionFromTheCarInTextAlone() = runTest {
        val parts = OttoCallParts(this, AudioMode.ChatOnly)
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("Any codes?")
        delay(2_000)
        calling.cancel()
        val lines = parts.call.transcript.value
        assertEquals(listOf(Who.Otto, Who.Otto, Who.User, Who.Otto), lines.map { it.who })
        assertTrue("GTI" in lines[1].text, "followed the pickup with ${lines[1].text}")
        assertEquals(listOf("Any codes?", "You have one code, P0420."), lines.drop(2).map { it.text })
        assertEquals(listOf(gtiWithACatalystCode), parts.model.asked.map { it.car })
        assertEquals(emptyList(), parts.textToSpeech.spoken)
        assertEquals(emptyList(), parts.speaker.played)
    }

    @Test
    fun aCallLooksTheCarUpOnceAtTheStartAndTheToolAnswersFromThatLookup() = runTest {
        val parts = OttoCallParts(
            this,
            AudioMode.ChatOnly,
            tools = LiveCarTools(FakeCarReadings(), m3Car),
            knowledge = FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack), takesMs = 1_500),
            rounds = listOf(listOf(ModelEvent.ToolCall("look_up_known_issues", emptyMap())), listOf(ModelEvent.Text("BMW recalled the driver's air bag."))),
        )
        val calling = launch { parts.call.run() }
        delay(2_000)
        parts.call.type("Any recalls?")
        delay(2_000)
        calling.cancel()
        assertEquals(listOf(m3), parts.knowledge.asked)
        val answered = parts.model.asked.last().conversation.filterIsInstance<ModelMessage.ToolAnswered>().single()
        assertTrue("Campaign 20V017000" in answered.result, answered.result)
    }

    @Test
    fun hangingUpNeverWaitsForALookupThatIgnoresCancellation() = runTest {
        val parts = OttoCallParts(
            this,
            AudioMode.Speaker,
            tools = LiveCarTools(FakeCarReadings(), m3Car),
            knowledge = FakeVehicleKnowledge(KnowledgeLookup.Found(m3Pack), takesMs = 40_000, ignoresCancellation = true),
        )
        var endedAtMs: Long? = null
        val calling = launch {
            try {
                parts.call.run()
            } finally {
                endedAtMs = testScheduler.currentTime
            }
        }
        delay(1_000)
        calling.cancel()
        runCurrent()
        assertEquals(1_000L, endedAtMs)
        assertEquals(listOf(AudioMode.Speaker, null), parts.routing.routed)
        assertEquals(1.seconds, parts.call.length())
    }

    @Test
    fun aPhotoInAVoiceCallReachesTheModelWithTheCarAndShowsInTheTranscript() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker)
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.show(aCoolantLeak)
        delay(2_000)
        calling.cancel()
        val asked = parts.model.asked.single()
        assertEquals(gtiWithACatalystCode, asked.car)
        val followUp = parts.call.transcript.value[1].text
        assertEquals(listOf(ModelMessage.OttoSaid(followUp), ModelMessage.UserShowed(aCoolantLeak)), asked.conversation)
        assertEquals(TranscriptLine(Who.User, "", aCoolantLeak), parts.call.transcript.value.untimed()[2])
        assertEquals(listOf(followUp, "You have one code, P0420."), parts.textToSpeech.spoken)
    }

    @Test
    fun aPhotoReachesTheModelWhenTheUserSpeaksBeforeOttoAnswersIt() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, firstTokenMs = listOf(3_000, 350))
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.show(aCoolantLeak)
        delay(2_000)
        parts.call.inject("You see it?")
        delay(5_000)
        calling.cancel()
        val asked = parts.model.asked.last().conversation
        assertEquals(listOf(ModelMessage.UserShowed(aCoolantLeak), ModelMessage.UserSaid("You see it?")), asked.takeLast(2))
    }

    @Test
    fun theCallLengthCountsFromTheStartAndStopsWhenTheCallEnds() = runTest {
        val parts = OttoCallParts(this, AudioMode.ChatOnly)
        val calling = launch { parts.call.run() }
        delay(90.seconds)
        assertEquals(90.seconds, parts.call.length())
        calling.cancel()
        calling.join()
        delay(1.minutes)
        assertEquals(90.seconds, parts.call.length())
    }

    @Test
    fun backToBackCallsNeverPickUpWithTheSameClip() = runTest {
        val clips = ClipPicker(FakeClipLibrary(), Random(1))
        val pickups = List(20) {
            val parts = OttoCallParts(this, AudioMode.Speaker, clips)
            val calling = launch { parts.call.run() }
            delay(100)
            calling.cancel()
            calling.join()
            parts.speaker.played.first { it.what.startsWith("pickup") }.what
        }
        assertEquals(emptyList(), pickups.zipWithNext().filter { (a, b) -> a == b })
    }

    @Test
    fun withNoRecordedPickupTheCallLogsThePickupWhenTheSpokenGreetingStarts() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, ClipPicker(FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup), Random(1)))
        val calling = launch { parts.call.run() }
        delay(1_000)
        calling.cancel()
        assertEquals(listOf("pickup after_call_start_ms=250", "greeting_heard after_call_start_ms=800"), parts.log.filter { it.startsWith("pickup") || it.startsWith("greeting_heard") })
        assertEquals(parts.call.transcript.value.map { it.text }, parts.textToSpeech.spoken)
    }

    @Test
    fun aChatOnlyCallNeverRings() = runTest {
        val noRecordings = ClipPicker(FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup - ClipKind.Ring), Random(1))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, noRecordings)
        val calling = launch { parts.call.run() }
        delay(1_000)
        calling.cancel()
        assertEquals(emptyList(), parts.speaker.played)
        assertEquals(listOf(Who.Otto, Who.Otto), parts.call.transcript.value.map { it.who })
    }

    @Test
    fun aChatOnlyCallShowsTheGreetingAndTheFirstQuestionAsText() = runTest {
        val unrecorded = ClipPicker(FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup), Random(1))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, unrecorded, car = CarSnapshot.NoCar)
        val calling = launch { parts.call.run() }
        delay(1_000)
        calling.cancel()
        assertEquals(listOf(Who.Otto, Who.Otto), parts.call.transcript.value.map { it.who })
        assertEquals("Let's set up your car. What do you drive?", parts.call.transcript.value.last().text)
        assertEquals(emptyList(), parts.textToSpeech.spoken)
    }

    @Test
    fun aChatOnlyCallPutsTheQuestionItShowedIntoTheHistory() = runTest {
        val unrecorded = ClipPicker(FakeClipLibrary(FakeClipLibrary.recorded - ClipKind.Pickup), Random(1))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, unrecorded, car = CarSnapshot.NoCar)
        val calling = launch { parts.call.run() }
        delay(3_000)
        parts.call.type("A 2019 Golf.")
        delay(3_000)
        calling.cancel()
        calling.join()
        assertEquals(
            listOf(ModelMessage.OttoSaid("Let's set up your car. What do you drive?"), ModelMessage.UserSaid("A 2019 Golf.")),
            parts.model.asked.last().conversation.take(2),
        )
    }

    @Test
    fun aFollowUpThatMadeNoSoundInASpokenCallStaysOutOfTheHistory() = runTest {
        val parts = OttoCallParts(this, AudioMode.Speaker, silent = setOf("What's going on with GTI?"))
        val calling = launch { parts.call.run() }
        delay(5_000)
        parts.call.type("Any codes?")
        delay(3_000)
        calling.cancel()
        calling.join()
        assertEquals(ModelMessage.UserSaid("Any codes?"), parts.model.asked.last().conversation.first())
    }

    @Test
    fun typingOverAChatOnlyReplyKeepsTheCardForTheCodeAlreadyOnScreen() = runTest {
        val reply = listOf(ModelEvent.Text("You have one code, P0420. "), ModelEvent.Text("It is the catalyst."))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, rounds = listOf(reply, listOf(ModelEvent.Text("Sure."))), nextTokenMs = 1_000)
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("Any codes?")
        delay(800)
        parts.call.type("Wait, which one?")
        delay(3_000)
        calling.cancel()
        assertEquals(listOf("P0420"), parts.call.deck.value.cards.map { it.subject })
        assertTrue(parts.call.transcript.value.any { it.text == "You have one code, P0420. " }, parts.call.transcript.value.toString())
    }

    @Test
    fun aHoldOverAChatOnlyReplyKeepsTheCardForTheCodeAlreadyOnScreen() = runTest {
        val reply = listOf(ModelEvent.Text("You have one code, P0420. "), ModelEvent.Text("It is the catalyst."))
        val parts = OttoCallParts(this, AudioMode.ChatOnly, rounds = listOf(reply), nextTokenMs = 1_000)
        val calling = launch { parts.call.run() }
        delay(1_000)
        parts.call.type("Any codes?")
        delay(800)
        parts.holds.value = CallHold.Held(HoldCause.LossTransient)
        delay(2_000)
        parts.holds.value = CallHold.Released
        delay(3_000)
        calling.cancel()
        assertEquals(listOf("P0420"), parts.call.deck.value.cards.map { it.subject })
    }

    @Test
    fun typingOverASpokenReplyMidwayThroughTheCodesSentenceShowsNoCard() = runTest {
        val reply = listOf(ModelEvent.Text("You have one code, P0420. "), ModelEvent.Text("It is the catalyst."))
        val parts = OttoCallParts(this, AudioMode.Speaker, rounds = listOf(reply, listOf(ModelEvent.Text("Sure."))))
        val calling = launch { parts.call.run() }
        delay(5_000)
        parts.call.type("Any codes?")
        delay(800)
        parts.call.type("Wait, which one?")
        delay(3_000)
        calling.cancel()
        assertEquals("You have one code, P0420.", parts.textToSpeech.spoken[1])
        assertEquals(emptyList(), parts.call.deck.value.cards)
    }
}

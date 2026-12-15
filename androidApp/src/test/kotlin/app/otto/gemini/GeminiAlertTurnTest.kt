package app.otto.gemini

import app.otto.model.TemperatureUnit
import app.otto.model.Units
import app.otto.voice.AdapterSeen
import app.otto.voice.CarAlert
import app.otto.voice.CarCode
import app.otto.voice.ModelMessage
import app.otto.voice.ModelRequest
import app.otto.voice.Recall
import app.otto.voice.noIssueRecords
import app.otto.voice.noLiveData
import app.otto.voice.scannedWithNothingMissing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Instant
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone

class GeminiAlertTurnTest {
    private val gti = scannedWithNothingMissing("GTI", Instant.parse("2026-12-11T08:00:00Z"), Instant.parse("2026-12-11T09:30:00Z"), listOf(CarCode("P0420", "Catalyst efficiency below threshold")))
    private val recall = Recall(listOf("does their own oil changes"), emptyList())
    private val asked = ModelRequest(gti, AdapterSeen.Before, noIssueRecords, listOf(ModelMessage.UserSaid("Any codes?")), noLiveData, TimeZone.UTC)
    private val heat = ModelMessage.AppNoticed.Drive(listOf(CarAlert.HotEngine(coolant = 117, limit = 115, unit = TemperatureUnit.Celsius)))

    @Test
    fun aDriveAlertIsANewAlertTurnAndEveryOtherTurnIsAVoiceTurn() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val alerted = asked.conversation + listOf(ModelMessage.OttoSaid("One code, P0420."), heat)
        val allowed = alerted + listOf(ModelMessage.OttoSaid("The engine is hot."), ModelMessage.AppNoticed.BluetoothAllowed)
        val next = allowed + listOf(ModelMessage.OttoSaid("Thanks."), ModelMessage.UserSaid("Should I pull over?"))
        listOf(asked.conversation, alerted, allowed, next).forEach { model.stream(asked.copy(conversation = it)).toList() }
        val turns = stream.turns.drop(1)
        assertEquals(listOf(GeminiTurn.Kind.User, GeminiTurn.Kind.Alert, GeminiTurn.Kind.User, GeminiTurn.Kind.User), turns.map { it.kind })
        assertEquals(turns.size, turns.map { it.id }.toSet().size)
    }

    @Test
    fun aDriveAlertBeforeAnyQuestionGetsAnAlertIdAndNotTheGreetingsTurn() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        val opening = stream.turns.single()
        model.warmUp(recall)
        model.stream(asked.copy(conversation = listOf(ModelMessage.OttoSaid("Hi, this is Otto."), heat))).toList()
        val alert = stream.turns.last()
        assertEquals(GeminiTurn.Kind.Alert, alert.kind)
        assertNotEquals(opening.id, alert.id)
        assertEquals("${opening.id.substringBeforeLast('-')}-alert-1", alert.id)
    }

    @Test
    fun alertsDoNotShiftTheIdOfTheUsersNextQuestion() = runTest {
        val stream = FakeGeminiStream("text/reply.sse")
        val model = GeminiLanguageModel(stream, Units.UsCustomary)
        model.warmUp(recall)
        val answered = asked.conversation + ModelMessage.OttoSaid("One code, P0420.")
        val quiet = answered + ModelMessage.UserSaid("Is it safe to drive?")
        val alerted = answered + listOf(heat, ModelMessage.OttoSaid("The engine is hot."), ModelMessage.UserSaid("Is it safe to drive?"))
        listOf(quiet, alerted).forEach { model.stream(asked.copy(conversation = it)).toList() }
        val (withoutAlert, withAlert) = stream.turns.drop(1)
        assertEquals(withoutAlert, withAlert)
    }
}

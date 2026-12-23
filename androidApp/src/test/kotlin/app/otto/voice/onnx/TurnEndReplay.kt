package app.otto.voice.onnx

import app.otto.voice.AudioWindow
import app.otto.voice.TurnDetector
import app.otto.voice.TurnEvent
import app.otto.voice.TurnTimer
import app.otto.voice.WordsSoFar
import app.otto.voice.turn.SileroVoiceActivity
import app.otto.voice.turn.SmartTurnEnd
import app.otto.voice.turn.TurnModels
import app.otto.voice.turn.TurnOneListener
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class TurnEndReplay {
    private class Partial(val atMs: Int, val text: String)

    private class Ended(val atMs: Long, val reason: String, val pausedAtMs: List<Long>)

    @Test
    fun writesWhenOttosTurnDetectorEndsEachBenchClip() {
        val folder = File(requireNotNull(System.getProperty(FOLDER_PROPERTY)) { "run it with tools/bench/turn_end/run.py" })
        val clips = Json.parseToJsonElement(File(folder, "clips.json").readText()).jsonArray.map { it.jsonObject }
        val rounds = System.getProperty(ROUNDS_PROPERTY)?.toInt() ?: 1
        val silero = TurnGolden.session(TurnModels.SILERO, TurnModels.SILERO_THREADS)
        val smartTurn = TurnGolden.session(TurnModels.SMART_TURN, TurnModels.SMART_TURN_THREADS)
        val turnOne = TurnGolden.session(TurnModels.TURN_ONE, TurnModels.TURN_ONE_THREADS)
        val results = buildJsonObject {
            for (clip in clips) {
                val name = clip.getValue("name").jsonPrimitive.content
                val pcm = pcm(File(folder, clip.getValue("pcm").jsonPrimitive.content))
                val partials = partials(clip.getValue("partials").jsonArray)
                put(name, buildJsonArray {
                    repeat(rounds) {
                        val words = WordsSoFar()
                        val detector = TurnDetector(
                            SileroVoiceActivity(CompletableDeferred(OrtSileroModel(silero))),
                            SmartTurnEnd(CompletableDeferred(OrtSmartTurnModel(smartTurn))),
                            TurnTimer(TimeSource.Monotonic) {},
                            words = words,
                            listener = TurnOneListener(CompletableDeferred(OrtTurnOneModel(turnOne))),
                        )
                        add(JsonArray(replay(detector, words, pcm, partials).map(::json)))
                    }
                })
            }
        }
        silero.close()
        smartTurn.close()
        turnOne.close()
        File(folder, "ours.json").writeText(results.toString())
    }

    private fun replay(detector: TurnDetector, words: WordsSoFar, pcm: ShortArray, partials: List<Partial>): List<Ended> = runBlocking {
        val start = TimeSource.Monotonic.markNow()
        val feeding = launch {
            for (partial in partials) {
                delay((partial.atMs.milliseconds - start.elapsedNow()).coerceAtLeast(0.milliseconds))
                words.heard(partial.text)
            }
        }
        val ended = mutableListOf<Ended>()
        val pausedAtMs = mutableListOf<Long>()
        detector.events(inRealTime(pcm, start), playing = { false }).collect { event ->
            val atMs = start.elapsedNow().inWholeMilliseconds
            if (event == TurnEvent.UserPaused) pausedAtMs += atMs
            if (event is TurnEvent.UserFinished) {
                ended += Ended(atMs, event.reason.wire, pausedAtMs.toList())
                pausedAtMs.clear()
            }
        }
        feeding.cancel()
        ended
    }

    private fun json(ended: Ended) = JsonObject(
        mapOf(
            "at_ms" to JsonPrimitive(ended.atMs),
            "reason" to JsonPrimitive(ended.reason),
            "paused_at_ms" to JsonArray(ended.pausedAtMs.map(::JsonPrimitive)),
        ),
    )

    private fun inRealTime(pcm: ShortArray, start: TimeSource.Monotonic.ValueTimeMark): Flow<AudioWindow> = flow {
        pcm.toList().chunked(AudioWindow.SAMPLES).filter { it.size == AudioWindow.SAMPLES }.forEachIndexed { i, samples ->
            delay(((i + 1) * AudioWindow.MS).milliseconds - start.elapsedNow())
            emit(AudioWindow(samples.toShortArray(), TimeSource.Monotonic.markNow()))
        }
    }

    private fun partials(json: JsonArray): List<Partial> =
        json.map { it.jsonObject }.map { Partial(it.getValue("at_ms").jsonPrimitive.int, it.getValue("text").jsonPrimitive.content) }

    private fun pcm(file: File): ShortArray {
        val samples = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        return ShortArray(samples.remaining()).also { samples.get(it) }
    }

    companion object {
        const val FOLDER_PROPERTY = "otto.turnends.dir"
        const val ROUNDS_PROPERTY = "otto.turnends.rounds"
    }
}

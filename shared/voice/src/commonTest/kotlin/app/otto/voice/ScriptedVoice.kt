package app.otto.voice

import kotlin.time.ComparableTimeMark
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestCoroutineScheduler

data class Heard(val ms: Int, val prob: Float, val level: Int)

val silence = Heard(0, 0.05f, 200)

fun speech(ms: Int, level: Int = 20_000) = Heard(ms, 0.9f, level)

fun quiet(ms: Int) = silence.copy(ms = ms)

fun echo(ms: Int) = Heard(ms, 0.3f, 4_000)

class ScriptedVoice(private vararg val script: Heard) : VoiceActivity, Microphone {
    override fun windows(): Flow<AudioWindow> = flow {
        for (part in script) {
            repeat(part.ms / AudioWindow.MS) {
                delay(AudioWindow.MS.toLong())
                emit(windowOf(part, capturedNow()))
            }
        }
    }

    override suspend fun speechProbability(window: AudioWindow): Float = probabilityOf(window)

    fun probabilityOf(window: AudioWindow): Float = window.pcm[1] / SCALE

    companion object {
        private const val SCALE = 1_000f

        fun windowOf(heard: Heard, capturedAt: ComparableTimeMark) =
            AudioWindow(shortArrayOf(heard.level.toShort(), (heard.prob * SCALE).toInt().toShort()), capturedAt)

        suspend fun capturedNow(): ComparableTimeMark =
            checkNotNull(currentCoroutineContext()[TestCoroutineScheduler]) { "scripted audio runs only under runTest" }.timeSource.markNow()
    }
}

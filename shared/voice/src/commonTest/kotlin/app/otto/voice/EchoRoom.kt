package app.otto.voice

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow

class EchoRoom(private val speaker: Speaker, private vararg val cues: Cue) : VoiceActivity, Microphone {
    data class Cue(val afterOttoStops: Int, val waitMs: Int, val heard: Heard)

    private val decoder = ScriptedVoice()
    private var stops = 0
    private var wasPlaying = false

    override fun windows(): Flow<AudioWindow> = flow {
        for (cue in cues) {
            var waited = 0
            while (stops < cue.afterOttoStops) {
                check(waited++ < MAX_WAIT_WINDOWS) { "Otto never stopped talking ${cue.afterOttoStops} times" }
                hear(null)
            }
            repeat(cue.waitMs / AudioWindow.MS) { hear(null) }
            repeat(cue.heard.ms / AudioWindow.MS) { hear(cue.heard) }
        }
        repeat(END_MS / AudioWindow.MS) { hear(null) }
    }

    override suspend fun speechProbability(window: AudioWindow): Float = decoder.probabilityOf(window)

    private suspend fun FlowCollector<AudioWindow>.hear(user: Heard?) {
        delay(AudioWindow.MS.toLong())
        val playing = speaker.playing
        if (wasPlaying && !playing) stops++
        wasPlaying = playing
        val heard = user ?: if (playing) echo(AudioWindow.MS) else silence
        emit(ScriptedVoice.windowOf(heard, ScriptedVoice.capturedNow()))
    }

    private companion object {
        const val END_MS = 3_000
        const val MAX_WAIT_WINDOWS = 1_000
    }
}

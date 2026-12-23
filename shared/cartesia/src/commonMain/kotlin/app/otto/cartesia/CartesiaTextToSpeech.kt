package app.otto.cartesia

import app.otto.voice.Pcm16Joiner
import app.otto.voice.ReplyAudio
import app.otto.voice.SpeechSound
import app.otto.voice.TextToSpeech
import app.otto.voice.Tone
import app.otto.voice.VoiceLog
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CartesiaTextToSpeech(
    private val sockets: CartesiaSockets,
    private val tokens: CartesiaTokens,
    private val log: VoiceLog,
    private val speaker: () -> SonicSpeaker,
) : TextToSpeech {
    private val opening = Mutex()
    private var socket: SonicSocket? = null

    override suspend fun warmUp() {
        open().awaitReady()
    }

    override fun close() {
        socket?.close()
    }

    override fun speak(sentences: Flow<String>, tone: Tone): Flow<SpeechSound> = flow {
        val socket = open()
        val (context, replies) = socket.open()
        val speaker = speaker()
        coroutineScope {
            val writing = launch {
                sentences.collectIndexed { index, sentence ->
                    val first = index == 0
                    socket.write(context, SonicWire.words(context, if (first) sentence else " $sentence", tone, speaker, first))
                    socket.write(context, SonicWire.flush(context, tone, speaker))
                }
                socket.write(context, SonicWire.end(context, tone, speaker))
            }
            try {
                soundOf(socket, context, replies)
                if (writing.isActive) log.write("tts_context ended_early")
            } finally {
                writing.cancel()
            }
        }
    }

    private suspend fun FlowCollector<SpeechSound>.soundOf(socket: SonicSocket, context: String, replies: ReceiveChannel<SonicMessage>) {
        var finished = false
        try {
            val samples = Pcm16Joiner()
            var last: SpeechSound? = null
            for (reply in replies) {
                val sound = when (reply) {
                    is SonicMessage.Audio -> samples.join(reply.bytes).takeIf { it.isNotEmpty() }?.let { SpeechSound.Audio(ReplyAudio(it)) }
                    is SonicMessage.Flushed -> SpeechSound.SentenceEnd.takeIf { last is SpeechSound.Audio }
                    is SonicMessage.Done -> break
                    is SonicMessage.Refused -> throw CartesiaAccount.checked(CartesiaFailed("${CartesiaWire.TEXT_TO_SPEECH} refused: ${reply.reason}", reply.status))
                    is SonicMessage.Ignored, is SonicMessage.Unreadable -> null
                } ?: continue
                emit(sound)
                last = sound
            }
            finished = true
            if (samples.halfSampleLeft) throw CartesiaFailed("${CartesiaWire.TEXT_TO_SPEECH} audio ended mid-sample")
            if (last == null) throw CartesiaFailed("${CartesiaWire.TEXT_TO_SPEECH} sent no audio")
        } finally {
            socket.stop(context, finished)
        }
    }

    private suspend fun open(): SonicSocket = opening.withLock {
        socket?.takeUnless { it.broken } ?: SonicSocket(sockets, tokens.current(), log).also {
            if (socket != null) log.write("tts_socket replaced reason=closed")
            socket = it
        }
    }
}

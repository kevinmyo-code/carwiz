package app.otto.cartesia

import app.otto.voice.Pcm16Joiner
import app.otto.voice.ReplyAudio
import app.otto.voice.TextToSpeech
import app.otto.voice.Tone
import app.otto.voice.VoiceLog
import app.otto.voice.WrittenSpeech
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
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

    override val writing = WrittenSpeech { pieces, tone -> written(pieces, tone) }

    override fun close() {
        socket?.close()
    }

    override fun speak(sentence: String, tone: Tone): Flow<ReplyAudio> = flow {
        val socket = open()
        val (context, replies) = socket.start(sentence, tone, speaker())
        audioOf(socket, context, replies)
    }

    private fun written(pieces: Flow<String>, tone: Tone): Flow<ReplyAudio> = flow {
        val socket = open()
        val (context, replies) = socket.open()
        val speaker = speaker()
        coroutineScope {
            val writing = launch {
                var first = true
                pieces.collect {
                    socket.write(context, it, tone, speaker, more = true, first = first)
                    first = false
                }
                socket.write(context, "", tone, speaker, more = false, first = first)
            }
            try {
                audioOf(socket, context, replies)
            } finally {
                writing.cancel()
            }
        }
    }

    private suspend fun FlowCollector<ReplyAudio>.audioOf(socket: SonicSocket, context: String, replies: ReceiveChannel<SonicMessage>) {
        var finished = false
        try {
            val samples = Pcm16Joiner()
            var sentAudio = false
            for (reply in replies) {
                when (reply) {
                    is SonicMessage.Audio -> samples.join(reply.bytes).takeIf { it.isNotEmpty() }?.let {
                        emit(ReplyAudio(it))
                        sentAudio = true
                    }
                    is SonicMessage.Done -> break
                    is SonicMessage.Refused -> throw CartesiaAccount.checked(CartesiaFailed("${CartesiaWire.TEXT_TO_SPEECH} refused: ${reply.reason}", reply.status))
                    is SonicMessage.Ignored, is SonicMessage.Unreadable -> Unit
                }
            }
            finished = true
            if (samples.halfSampleLeft) throw CartesiaFailed("${CartesiaWire.TEXT_TO_SPEECH} audio ended mid-sample")
            if (!sentAudio) throw CartesiaFailed("${CartesiaWire.TEXT_TO_SPEECH} sent no audio")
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

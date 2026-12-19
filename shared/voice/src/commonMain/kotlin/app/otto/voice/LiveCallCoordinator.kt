package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class LiveCallCoordinator(
    private val microphone: Microphone,
    private val turns: TurnDetection,
    private val voice: SpeechToSpeech,
    private val speaker: Speaker,
    private val clips: ClipPicker,
    private val facts: LiveFacts,
    private val tools: LiveTools,
    private val live: () -> LiveWindow,
    private val timer: TurnTimer,
    private val log: VoiceLog,
    private val guard: CallGuard? = null,
) : CallCoordination {
    private sealed interface Input {
        class Turn(val event: TurnEvent) : Input

        class Live(val event: LiveEvent) : Input

        class Typed(val turn: ModelMessage.FromUser) : Input

        class Answered(val call: LiveEvent.ToolCall, val reply: ToolReply) : Input

        data object Window : Input

        data object Held : Input

        data object Resumed : Input

        data object ConnectionEnded : Input
    }

    private val callState = MutableStateFlow(CallState.PickingUp)
    override val state: StateFlow<CallState> = callState.asStateFlow()
    override val stop: StateFlow<AccountStop?> = MutableStateFlow(null)
    private val lines = Transcript(timer::callTime)
    override val transcript: StateFlow<List<TranscriptLine>> = lines.lines
    private val inbox = Channel<Input>(Channel.UNLIMITED)
    private var connection: LiveConnection? = null
    private var ottoLine: SendChannel<ReplyText>? = null
    private var tags = TagFilter()
    private val userLines = mutableListOf<String>()
    private var heard = ""
    private var userTurns = 0
    private var userTalking = false
    private var ottoSpoke = false
    private var answering = false
    private var toolsRunning = 0
    private var onHold = false
    private var greeted = false

    override suspend fun call() {
        var end = CallState.Ended
        try {
            route()
        } catch (limit: DailyLimitReached) {
            sayGoodbye(guard?.goodbye(limit) ?: Goodbye.DailyLimit)
        } catch (hangUp: OttoHangsUp) {
            sayGoodbye(hangUp.goodbye)
        } catch (e: Exception) {
            if (e !is CancellationException) end = CallState.Dropped
            throw e
        } finally {
            guard?.ended()
            connection?.close()
            speaker.stop()
            inbox.close()
            callState.value = end
        }
    }

    override fun type(text: String) {
        inbox.trySend(Input.Typed(ModelMessage.UserSaid(text)))
    }

    override fun inject(words: String) {
        require(words.isNotBlank()) { "an injected turn needs words" }
        inbox.trySend(Input.Typed(ModelMessage.UserSaid(words)))
    }

    override fun show(photo: Photo) {
        inbox.trySend(Input.Typed(ModelMessage.UserShowed(photo)))
    }

    override fun notice(turn: ModelMessage.AppNoticed.BluetoothAllowed) = Unit

    override fun alerted(raised: RaisedAlert, promised: Boolean): Boolean = false

    override fun hold() {
        inbox.trySend(Input.Held)
    }

    override fun resume() {
        inbox.trySend(Input.Resumed)
    }

    private suspend fun route() = coroutineScope {
        timer.callStarted()
        ring()
        val opened = voice.open(facts.setup()).also { connection = it }
        val mic = LiveMic(opened::heard)
        opened.ask(LivePrompts.greet(greetingWords()))
        val windows = microphone.windows().onEach {
            mic.heard(it)
            inbox.trySend(Input.Window)
        }
        val events = opened.events.map<LiveEvent, Input>(Input::Live).onCompletion { if (it == null) emit(Input.ConnectionEnded) }
        merge(turns.events(windows) { speaker.playing }.map(Input::Turn), events, inbox.receiveAsFlow()).collect { input ->
            when (input) {
                is Input.Turn -> heardTurn(input.event, opened, mic)
                is Input.Live -> heardLive(input.event)
                is Input.Typed -> typed(input.turn, opened)
                is Input.Answered -> {
                    toolsRunning--
                    opened.answer(input.call, input.reply)
                }
                Input.Window -> checkLine()
                Input.Held -> {
                    onHold = true
                    speaker.stop()
                    if (userTalking) userFinished(opened, mic)
                }
                Input.Resumed -> onHold = false
                Input.ConnectionEnded -> throw LiveConnectionEnded()
            }
        }
    }

    private suspend fun CoroutineScope.heardTurn(event: TurnEvent, opened: LiveConnection, mic: LiveMic) {
        when (event) {
            is TurnEvent.UserStarted -> if (!onHold) userStarted(event, opened, mic)
            TurnEvent.BargeIn -> {
                speaker.stop()
                tools.interrupted()
                timer.speechStopped()
            }
            is TurnEvent.UserFinished, TurnEvent.MicCut -> if (userTalking) userFinished(opened, mic)
            else -> Unit
        }
    }

    private suspend fun CoroutineScope.userStarted(event: TurnEvent.UserStarted, opened: LiveConnection, mic: LiveMic) {
        timer.turnStarted(callState.value, event.via, event.quiet, event.fromEchoTail)
        newUserTurn()
        facts.changed()?.let { opened.note(LivePrompts.factsChanged(it)) }
        LiveBlock.of(live()).takeIf { it.state is LiveState.Sampling }?.let { block ->
            timer.liveInTurn(block)
            opened.note(block.text)
        }
        opened.userStarted()
        mic.open(event.preRollWindows)
        userTalking = true
        callState.value = CallState.Listening
    }

    private fun userFinished(opened: LiveConnection, mic: LiveMic) {
        mic.close()
        opened.userFinished()
        userTalking = false
        answering = true
        callState.value = CallState.Thinking
    }

    private fun CoroutineScope.newUserTurn() {
        endOttoLine()
        lines.userDone()
        if (heard.isNotBlank()) userLines += heard
        heard = ""
        userTurns++
        ottoSpoke = false
    }

    private fun CoroutineScope.heardLive(event: LiveEvent) {
        when (event) {
            is LiveEvent.Audio -> play(event.audio)
            is LiveEvent.UserWords -> {
                heard += event.text
                lines.userSaying(heard.trim())
            }
            is LiveEvent.OttoWords -> ottoWords(event.text)
            is LiveEvent.ToolCall -> runTool(event)
            LiveEvent.Interrupted -> {
                speaker.stop()
                endOttoLine()
            }
            LiveEvent.TurnDone -> {
                endOttoLine()
                answering = false
                if (!speaker.playing && !userTalking) callState.value = CallState.Listening
            }
            is LiveEvent.Usage -> log.write("live_usage in=${event.input} cached=${event.cached} out=${event.output}")
        }
    }

    private fun play(audio: ReplyAudio) {
        if (userTalking || onHold) return
        if (!greeted) timer.pickupHanded(speaker.untilQuiet)
        greeted = true
        timer.answerAudioHanded()
        speaker.play(audio)
        ottoSpoke = true
        callState.value = CallState.Speaking
    }

    private fun CoroutineScope.ottoWords(text: String) {
        val line = ottoLine
        val words = tags.feed(text).let { if (line == null) it.trimStart() else it }
        if (words.isEmpty()) return
        val open = line ?: Channel<ReplyText>(Channel.UNLIMITED).also { opened ->
            ottoLine = opened
            launch { lines.ottoSaying(opened.receiveAsFlow()).collect {} }
        }
        open.trySend(ReplyText(words, Tone.Advisor))
    }

    private fun endOttoLine() {
        ottoLine?.close()
        ottoLine = null
        tags = TagFilter()
    }

    private fun CoroutineScope.runTool(call: LiveEvent.ToolCall) {
        toolsRunning++
        val said = heard.trim().ifEmpty { null }
        val turn = UserTurn(userTurns, said, ottoSpoke, userLines + listOfNotNull(said))
        launch {
            val reply = try {
                tools.run(call, turn)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failed: Exception) {
                log.write("live_tool_failed tool=${call.name} cause=${VendorFailure.describe(failed)}")
                ToolReply(OttoBrief.TOOL_GAVE_NO_ANSWER)
            }
            inbox.send(Input.Answered(call, reply))
        }
    }

    private fun CoroutineScope.typed(turn: ModelMessage.FromUser, opened: LiveConnection) {
        newUserTurn()
        lines.userSent(turn)
        when (turn) {
            is ModelMessage.UserSaid -> {
                heard = turn.text
                opened.ask(turn.text)
            }
            is ModelMessage.UserShowed -> opened.ask(LivePrompts.PHOTO, turn.photo)
            is ModelMessage.AppNoticed -> Unit
        }
        answering = true
        callState.value = CallState.Thinking
    }

    private fun CoroutineScope.checkLine() {
        if (callState.value == CallState.Speaking && !speaker.playing && !answering) callState.value = CallState.Listening
        val check = guard?.heard(activity(), timer.callTime()) ?: return
        when (check) {
            LineCheck.CarryOn -> Unit
            LineCheck.AskStillThere -> askStillThere()
            is LineCheck.HangUp -> throw OttoHangsUp(check.goodbye)
        }
    }

    private fun activity(): LineActivity = when {
        userTalking -> LineActivity.User
        speaker.playing -> LineActivity.Otto
        answering || toolsRunning > 0 -> LineActivity.Answering
        else -> LineActivity.Quiet
    }

    private fun ring() = when (val ring = clips.ring()) {
        is Ring.Recorded -> speaker.play(ring.clip)
        Ring.Tone -> speaker.play(RingTone.audio)
    }

    private suspend fun greetingWords(): String {
        val greeting = clips.greeting(facts.opening())
        return listOfNotNull(greeting.pickup.words, greeting.followUp?.words).joinToString(" ")
    }

    private fun askStillThere() {
        val line = clips.stillThere()
        if (line is OttoLine.Recorded) speaker.play(line.clip)
        lines.ottoSaid(line.words)
        timer.askedStillThere()
    }

    private suspend fun sayGoodbye(goodbye: Goodbye) {
        val said = clips.goodbye(goodbye).filterIsInstance<OttoLine.Recorded>()
        lines.ottoSaid(said.joinToString(" ") { it.words })
        callState.value = CallState.Speaking
        said.forEach { speaker.play(it.clip) }
        timer.saidGoodbye(goodbye)
        delay(speaker.untilQuiet)
    }

    private class LiveConnectionEnded : Exception("the speech-to-speech connection ended before the call did")
}

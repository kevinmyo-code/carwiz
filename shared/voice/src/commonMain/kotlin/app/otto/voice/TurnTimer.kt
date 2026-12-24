package app.otto.voice

import kotlin.time.Duration
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class TurnTimer(private val clock: TimeSource, private val marks: TurnMarks) {
    private var callStart: TimeMark? = null
    private var turnEnd: TimeMark? = null
    private var lastWord: TimeMark? = null
    private var textDueFrom: TimeMark? = null
    private var bargeIn: TimeMark? = null
    private var pausedLastWord: TimeMark? = null

    fun stopwatch(): TimeMark = clock.markNow()

    fun callStarted() {
        callStart = clock.markNow()
    }

    fun callTime(): Duration = callStart?.elapsedNow() ?: Duration.ZERO

    fun pickupHanded(heardIn: Duration) {
        val start = checkNotNull(callStart) { "pickup before the call started" }
        val handed = start.elapsedNow()
        marks.mark(TurnMark.Pickup(handed))
        marks.mark(TurnMark.GreetingHeard(handed + heardIn))
    }

    fun openingSkipped(wait: VendorWait) = marks.mark(TurnMark.OpeningSkipped(wait))

    fun turnEndCheckFailed(cause: String) = marks.mark(TurnMark.TurnEndCheckFailed(cause))

    fun turnEndChecked(score: Float, over: Float?, took: Duration) = marks.mark(TurnMark.TurnEndChecked(score, over, took))

    fun turnListenerFailed(cause: String) = marks.mark(TurnMark.TurnListenerFailed(cause))

    fun turnOver(score: Float, silence: Duration, took: Duration) = marks.mark(TurnMark.TurnOver(score, silence, took))

    fun userPaused(afterLastWord: Duration) {
        pausedLastWord = clock.markNow() - afterLastWord
    }

    fun turnEnded(reason: TurnEndReason, afterLastWord: Duration, silenceHeard: Duration = afterLastWord) {
        pausedLastWord = null
        val ended = clock.markNow()
        turnEnd = ended
        lastWord = ended - afterLastWord
        textDueFrom = lastWord
        marks.mark(TurnMark.EndOfTurn(reason, afterLastWord, silenceHeard))
    }

    fun typedTurnStarted() {
        answerDueFrom(null)
        marks.mark(TurnMark.TypedTurn)
    }

    fun appTurnStarted() {
        answerDueFrom(null)
        marks.mark(TurnMark.AppTurn)
    }

    fun speechToTextSteps(): (SpeechToTextStep) -> Unit {
        val ended = turnEnd ?: return {}
        return { step -> marks.mark(TurnMark.SpeechToTextTail(step, ended.elapsedNow())) }
    }

    fun modelRequested() {
        val ended = turnEnd ?: return
        turnEnd = null
        marks.mark(TurnMark.ModelRequest(ended.elapsedNow()))
    }

    fun speculationStarted(chars: Int) {
        pausedLastWord?.let { return marks.mark(TurnMark.SpeculationOnPause(it.elapsedNow(), chars)) }
        val ended = turnEnd ?: return
        val word = lastWord ?: return
        marks.mark(TurnMark.SpeculationStart(ended.elapsedNow(), word.elapsedNow(), chars))
    }

    fun speculationKept(saved: Duration) {
        turnEnd = null
        marks.mark(TurnMark.SpeculationKept(saved))
    }

    fun speculationDiscarded(loss: SpeculationLoss) = marks.mark(TurnMark.SpeculationDiscarded(loss))

    fun speechToTextSetUpWaited(since: TimeMark) = marks.mark(TurnMark.SpeechToTextSetUpWait(since.elapsedNow()))

    fun liveInTurn(live: LiveBlock) = marks.mark(TurnMark.LiveInTurn(live.text.length, live.newestAge, live.state))

    fun firstToken(round: Int, since: TimeMark) = marks.mark(TurnMark.ModelFirstToken(round, since.elapsedNow()))

    fun modelRoundEmpty(round: Int, finish: ModelFinish) = marks.mark(TurnMark.ModelRoundEmpty(round, finish))

    fun toolRefused(round: Int, tool: String) = marks.mark(TurnMark.ToolRefused(round, tool))

    fun toolRan(tool: String, since: TimeMark) = toolRan(tool, since.elapsedNow())

    fun toolRan(tool: String, took: Duration) = marks.mark(TurnMark.ToolTime(tool, took))

    fun quickCheckOffered() = marks.mark(TurnMark.QuickCheckOffered)

    fun buildFactsTold() = marks.mark(TurnMark.BuildFactsTold)

    fun buildFactsNotSaved(failed: Exception) = marks.mark(TurnMark.BuildFactsNotSaved(failed::class.simpleName ?: "Exception"))

    fun introduced() = marks.mark(TurnMark.Introduced)

    fun introductionFailed(step: IntroStep, failed: Exception) = marks.mark(TurnMark.IntroductionFailed(step, failed::class.simpleName ?: "Exception"))

    fun quickCheckOfferNotSaved(failed: Exception) = marks.mark(TurnMark.QuickCheckOfferNotSaved(failed::class.simpleName ?: "Exception"))

    fun toolCalled(call: ModelEvent.ToolCall) = marks.mark(TurnMark.ToolArgs(call.name, call.arguments))

    fun toolAnswered(tool: String, answer: String) = marks.mark(TurnMark.ToolAnswered(tool, answer))

    fun answerTextHanded() {
        val word = textDueFrom ?: return
        textDueFrom = null
        marks.mark(TurnMark.TtsFirstText(word.elapsedNow()))
    }

    fun silenceCut(length: Duration) = marks.mark(TurnMark.SilenceCut(length))

    fun answerAudioHanded(behindSound: Duration) {
        val word = lastWord ?: return
        lastWord = null
        marks.mark(TurnMark.FirstAudio(word.elapsedNow(), behindSound))
    }

    fun timedOut(wait: VendorWait, since: TimeMark) = marks.mark(TurnMark.TimedOut(wait, since.elapsedNow()))

    fun vendorFailed(wait: VendorWait, since: TimeMark, cause: String) = marks.mark(TurnMark.VendorFailed(wait, since.elapsedNow(), cause))

    fun heardNoWords(since: TimeMark) = marks.mark(TurnMark.HeardNoWords(since.elapsedNow()))

    fun turnStarted(state: CallState, via: TurnStartVia, quiet: Duration?, fromEchoTail: EchoTailStart?) =
        marks.mark(TurnMark.TurnStart(state, via, quiet, fromEchoTail))

    fun echoTailSpeech(spoke: Duration, at: Duration, peak: Int, floor: Int) = marks.mark(TurnMark.EchoTailSpeech(spoke, at, peak, floor))

    fun turnLetGo(why: WordsMissing) = marks.mark(TurnMark.TurnLetGo(why))

    fun nodWentBy() {
        answerDueFrom(null)
        marks.mark(TurnMark.TurnLetGo(WhyLetGo.OnlyANod))
    }

    fun nodWaited(since: TimeMark) {
        answerDueFrom(clock.markNow())
        marks.mark(TurnMark.NodWaited(since.elapsedNow()))
    }

    fun turnDropped(missed: VendorTrouble) = marks.mark(TurnMark.TurnDropped(missed.wait, WordsMissing.of(missed)))

    fun finalFromInterim(chars: Int, why: WordsMissing) = marks.mark(TurnMark.FinalFromInterim(chars, why))

    fun replyCut(reason: CutReason, shownChars: Int, spokenChars: Int) = marks.mark(TurnMark.ReplyCut(reason, shownChars, spokenChars))

    fun followUpMissed(window: Duration) = marks.mark(TurnMark.FollowUpMissed(window))

    fun resumeResay(chars: Int) = marks.mark(TurnMark.ResumeResay(chars))

    fun resayDropped(heldFor: Duration) = marks.mark(TurnMark.ResayDropped(heldFor))

    fun greetingCut(reason: CutReason, shownChars: Int, spokenChars: Int) = marks.mark(TurnMark.GreetingCut(reason, shownChars, spokenChars))

    fun fillerPlayed(since: TimeMark) = marks.mark(TurnMark.FillerPlayed(since.elapsedNow()))

    fun fillerSkipped(reason: FillerSkip) = marks.mark(TurnMark.FillerSkipped(reason))

    fun ackPlayed(kind: ClipKind) = marks.mark(TurnMark.AckPlayed(kind, lastWord?.elapsedNow()))

    fun apologyPlayed(reason: ApologyReason) = marks.mark(TurnMark.ApologyPlayed(reason))

    fun askedStillThere() = marks.mark(TurnMark.AskedStillThere)

    fun modelPrimed(since: TimeMark) = marks.mark(TurnMark.ModelPrimed(since.elapsedNow()))

    fun modelPrimeFailed(failed: Exception) = marks.mark(TurnMark.ModelPrimeFailed(failed::class.simpleName ?: "Exception"))

    fun modelRewarmed(quiet: Duration, since: TimeMark) = marks.mark(TurnMark.ModelRewarmed(quiet, since.elapsedNow()))

    fun modelRewarmFailed(quiet: Duration, failed: Exception) = marks.mark(TurnMark.ModelRewarmFailed(quiet, failed::class.simpleName ?: "Exception"))

    fun saidGoodbye(goodbye: Goodbye) = marks.mark(TurnMark.SaidGoodbye(goodbye))

    fun callStopped(stop: AccountStop) = marks.mark(TurnMark.CallStopped(stop))

    fun confirmFixed(tools: List<OttoTool>, next: ConfirmNext) = marks.mark(TurnMark.ConfirmFixed(tools, next))

    fun toneSet(read: ToneRead) = marks.mark(TurnMark.ToneSet(read.tone, read.source))

    fun toneGuarded(from: Tone, to: Tone) = marks.mark(TurnMark.ToneGuarded(from, to))

    fun userCue(read: CueRead) = marks.mark(TurnMark.UserCueRead(read.cue, read.source))

    fun bargeInHeard() {
        bargeIn = clock.markNow()
    }

    fun bargeInOver() {
        bargeIn = null
    }

    fun speechStopped() {
        val heard = bargeIn ?: return
        bargeIn = null
        marks.mark(TurnMark.BargeInStop(heard.elapsedNow()))
    }

    fun bargeInSwitched(on: Boolean, floor: Int) = marks.mark(TurnMark.BargeInSwitched(on, floor))

    private fun answerDueFrom(moment: TimeMark?) {
        turnEnd = moment
        lastWord = moment
        textDueFrom = moment
    }
}

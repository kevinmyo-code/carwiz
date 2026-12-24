package app.otto.voice

import kotlin.time.Duration

sealed interface TurnMark {
    data class Pickup(val afterCallStart: Duration) : TurnMark

    data class GreetingHeard(val afterCallStart: Duration) : TurnMark

    data class OpeningSkipped(val wait: VendorWait) : TurnMark

    data class FollowUpMissed(val window: Duration) : TurnMark

    data class TurnEndCheckFailed(val cause: String) : TurnMark

    data class TurnEndChecked(val score: Float, val over: Float?, val took: Duration) : TurnMark

    data class TurnListenerFailed(val cause: String) : TurnMark

    data class TurnOver(val score: Float, val silence: Duration, val took: Duration) : TurnMark

    data class EndOfTurn(val reason: TurnEndReason, val afterLastWord: Duration, val silenceHeard: Duration = afterLastWord) : TurnMark

    data class SpeechToTextSetUpWait(val took: Duration) : TurnMark

    data class SpeechToTextTail(val step: SpeechToTextStep, val afterTurnEnd: Duration) : TurnMark

    data class ModelRequest(val afterTurnEnd: Duration) : TurnMark

    data class SpeculationStart(val afterTurnEnd: Duration, val afterLastWord: Duration, val chars: Int) : TurnMark

    data class SpeculationOnPause(val afterLastWord: Duration, val chars: Int) : TurnMark

    data class SpeculationKept(val saved: Duration) : TurnMark

    data class SpeculationDiscarded(val loss: SpeculationLoss) : TurnMark

    data class LiveInTurn(val chars: Int, val newestAge: Duration?, val state: LiveState) : TurnMark

    data class ModelFirstToken(val round: Int, val afterRequest: Duration) : TurnMark

    data class ModelRoundEmpty(val round: Int, val finish: ModelFinish) : TurnMark

    data class ToolRefused(val round: Int, val tool: String) : TurnMark

    data class ToolTime(val tool: String, val took: Duration) : TurnMark

    data class ToolArgs(val tool: String, val arguments: Map<String, String>) : TurnMark

    data class ToolAnswered(val tool: String, val answer: String) : TurnMark

    data object QuickCheckOffered : TurnMark

    data object Introduced : TurnMark

    data class IntroductionFailed(val step: IntroStep, val cause: String) : TurnMark

    data object BuildFactsTold : TurnMark

    data class BuildFactsNotSaved(val cause: String) : TurnMark

    data object TypedTurn : TurnMark

    data object AppTurn : TurnMark

    data class QuickCheckOfferNotSaved(val cause: String) : TurnMark

    data class TtsFirstText(val afterLastWord: Duration) : TurnMark

    data class SilenceCut(val length: Duration) : TurnMark

    data class FirstAudio(val afterLastWord: Duration, val behindSound: Duration) : TurnMark

    data class BargeInStop(val took: Duration) : TurnMark

    data class BargeInSwitched(val on: Boolean, val floor: Int) : TurnMark

    data class TimedOut(val wait: VendorWait, val after: Duration) : TurnMark

    data class VendorFailed(val wait: VendorWait, val after: Duration, val cause: String) : TurnMark

    data class HeardNoWords(val after: Duration) : TurnMark

    data class TurnStart(
        val state: CallState,
        val via: TurnStartVia = TurnStartVia.Vad,
        val quiet: Duration? = null,
        val fromEchoTail: EchoTailStart? = null,
    ) : TurnMark

    data class EchoTailSpeech(val spoke: Duration, val at: Duration, val peak: Int, val floor: Int) : TurnMark

    data class TurnLetGo(val why: WhyLetGo) : TurnMark

    data class NodWaited(val took: Duration) : TurnMark

    data class TurnDropped(val wait: VendorWait, val missing: WordsMissing) : TurnMark

    data class FinalFromInterim(val chars: Int, val why: WordsMissing) : TurnMark

    data class ReplyCut(val reason: CutReason, val shownChars: Int, val spokenChars: Int) : TurnMark

    data class ResumeResay(val chars: Int) : TurnMark

    data class ResayDropped(val heldFor: Duration) : TurnMark

    data class GreetingCut(val reason: CutReason, val shownChars: Int, val spokenChars: Int) : TurnMark

    data class FillerPlayed(val afterTurnEnd: Duration) : TurnMark

    data class FillerSkipped(val reason: FillerSkip) : TurnMark

    data class AckPlayed(val kind: ClipKind, val afterLastWord: Duration?) : TurnMark

    data class ApologyPlayed(val reason: ApologyReason) : TurnMark

    data object AskedStillThere : TurnMark

    data class ModelPrimed(val took: Duration) : TurnMark

    data class ModelPrimeFailed(val cause: String) : TurnMark

    data class ModelRewarmed(val quiet: Duration, val took: Duration) : TurnMark

    data class ModelRewarmFailed(val quiet: Duration, val cause: String) : TurnMark

    data class SaidGoodbye(val goodbye: Goodbye) : TurnMark

    data class CallStopped(val stop: AccountStop) : TurnMark

    data class ConfirmFixed(val tools: List<OttoTool>, val next: ConfirmNext) : TurnMark

    data class ToneSet(val tone: Tone, val source: ToneSource) : TurnMark

    data class ToneGuarded(val from: Tone, val to: Tone) : TurnMark

    data class UserCueRead(val cue: UserCue, val source: CueSource) : TurnMark
}

package app.otto.voice

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class CallLines(
    private val speechOut: SpeechOut,
    private val answerer: Answerer,
    private val lines: Transcript,
    private val timer: TurnTimer,
    private val recovery: TimeoutRecovery,
    private val intro: IntroCall,
    private val builds: BuildFactsCall,
    private val textOnly: () -> Boolean,
    private val showState: (CallState) -> Unit,
) {
    suspend fun open(count: TalkCount, call: CoroutineScope) {
        speechOut.ring()
        recovery.skipOpeningWhenVendorFails {
            val introducing = intro.due()
            val opening = answerer.opening()
            val greeting = if (introducing) speechOut.introduction(opening) else speechOut.greeting(opening)
            lateinit var pickupHeard: TimeMark
            speechOut.say(greeting.pickup, count::spoken) { heardIn ->
                pickupHeard = timer.stopwatch() + heardIn
                lines.ottoSaid(greeting.pickup.words)
                count.shown(ReplyText(greeting.pickup.words, Tone.Advisor))
                timer.pickupHanded(heardIn)
                showState(CallState.Speaking)
            }
            if (introducing) intro.heard(greeting.pickup, from = pickupHeard)
            greeting.followUp?.let { sayFollowUp(it, pickupHeard + FOLLOW_UP_WINDOW, count, builds.telling(opening, it.words, call)) }
        }
        showState(CallState.Listening)
    }

    suspend fun askStillThere() {
        val line = speechOut.stillThere()
        lines.ottoSaid(line.words)
        answerer.said(line.words)
        timer.askedStillThere()
        speechOut.say(line) {}
        showState(CallState.Listening)
    }

    suspend fun sayGoodbye(goodbye: Goodbye) {
        val said = speechOut.goodbye(goodbye)
        lines.ottoSaid(said.joinToString(" ") { it.words })
        showState(CallState.Speaking)
        said.forEach { speechOut.say(it) {} }
        timer.saidGoodbye(goodbye)
        speechOut.finishPlaying()
    }

    private suspend fun sayFollowUp(line: OttoLine.Spoken, readyBy: TimeMark, count: TalkCount, telling: BuildFactsTelling?) = coroutineScope {
        var ready = false
        var asked = false
        val ask = {
            if (!asked) answerer.said(line.words)
            asked = true
        }
        val saying = launch {
            val onSpoken = { sentence: SpokenSentence ->
                count.spoken(sentence)
                ask()
                telling?.spoken(sentence)
                Unit
            }
            recovery.sayAgainOnceWarm({ ready }) {
                speechOut.say(line, onSpoken) {
                    ready = true
                    lines.ottoSaid(line.words)
                    count.shown(ReplyText(line.words, line.tone))
                    if (textOnly()) {
                        ask()
                        telling?.shown()
                    }
                }
            }
        }
        val window = launch {
            delay(-readyBy.elapsedNow())
            if (!ready) {
                saying.cancel()
                timer.followUpMissed(FOLLOW_UP_WINDOW)
            }
        }
        saying.join()
        window.cancel()
    }

    companion object {
        val FOLLOW_UP_WINDOW = 2_500.milliseconds
    }
}

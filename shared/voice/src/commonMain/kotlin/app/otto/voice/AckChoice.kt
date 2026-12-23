package app.otto.voice

import app.otto.voice.AckSound.Alright
import app.otto.voice.AckSound.Gotcha
import app.otto.voice.AckSound.GotIt
import app.otto.voice.AckSound.Hmm
import app.otto.voice.AckSound.Mm
import app.otto.voice.AckSound.MmHm
import app.otto.voice.AckSound.OhMan
import app.otto.voice.AckSound.Okay
import app.otto.voice.AckSound.Right
import app.otto.voice.AckSound.So
import app.otto.voice.AckSound.Ugh
import app.otto.voice.AckSound.Uh
import app.otto.voice.AckSound.UhHuh
import app.otto.voice.AckSound.Um
import app.otto.voice.AckSound.Well
import app.otto.voice.AckSound.Yeah

internal enum class AckChoice(private vararg val fitting: AckSound, val filler: Boolean = true, private val fits: SaidTurn.() -> Boolean) {
    SaidNothingYet(fits = { onlyHesitates }),
    SomeoneIsHurtOrGone(filler = false, fits = { someoneIsHurtOrGone }),
    CallsOut(fits = { isSmallTalk }),
    WantsItAgain(fits = { UserCues.asksToRepeat(words) }),
    WantsTheAllClear(Hmm, So, Well, Um, Uh, fits = { wantsTheAllClear }),
    NamesADanger(Okay, GotIt, Right, Alright, fits = { namesADanger }),
    AsksOttoToDoSomething(Okay, GotIt, Right, Alright, fits = { asksForAnAction }),
    AsksAQuestion(Hmm, So, Well, Um, Uh, fits = { asksAQuestion }),
    ThanksOrLeaves(fits = { thanksOrLeaves }),
    HasMoreToSay(MmHm, Mm, UhHuh, Yeah, Gotcha, fits = { trailsOff }),
    FedUpWithOtto(Okay, GotIt, Right, Alright, fits = { UserCues.FrustratedWords.namedIn(words) }),
    HasBadNews(OhMan, Ugh, fits = { hasBadNews && !speaksOfOtto }),
    SaysNoOrLittle(Okay, GotIt, Right, Alright, fits = { saysNo || isAWordOrTwo }),
    TellsOttoSomething(MmHm, Mm, UhHuh, Yeah, Gotcha, Okay, GotIt, Right, Alright, fits = { true }),
    ;

    val sounds: List<AckSound> get() = fitting.toList()

    companion object {
        fun of(said: String): AckChoice {
            val turn = SaidTurn(said)
            return entries.first { it.fits(turn) }
        }
    }
}

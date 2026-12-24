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
    MakesSmallTalk(fits = { isSmallTalk || asksHowOttoIs }),
    WantsItAgain(fits = { UserCues.asksToRepeat(words) }),
    WantsTheAllClear(Hmm, Well, Um, Uh, fits = { wantsTheAllClear }),
    NamesADanger(Okay, GotIt, Right, fits = { namesADanger && !mayTakeAnOkayForAYes }),
    AsksOttoToDoSomething(Okay, GotIt, Alright, fits = { asksForAnAction }),
    ObjectsToOtto(Hmm, Well, Um, Uh, fits = { objectsToOtto }),
    AsksAQuestion(Hmm, Well, So, Um, Uh, fits = { asksAQuestion }),
    ThanksOrLeaves(fits = { thanksOrLeaves }),
    HasMoreToSay(MmHm, Mm, UhHuh, Yeah, Gotcha, fits = { trailsOff }),
    FedUpWithOtto(Okay, Hmm, fits = { UserCues.FrustratedWords.namedIn(words) }),
    HasBadNews(OhMan, Ugh, fits = { hasBadNews && !speaksOfOtto }),
    SaysItDidNotHelp(Hmm, OhMan, Mm, fits = { saysItDidNotHelp || hasBadNews }),
    SaysNoOrLittle(Okay, GotIt, Alright, fits = { saysNo || isAWordOrTwo }),
    MayTakeAnOkayForAYes(Hmm, Mm, fits = { mayTakeAnOkayForAYes }),
    TellsOfAProblem(Hmm, Okay, Mm, Right, fits = { tellsOfAProblem }),
    SpeaksOfOtto(Okay, Right, Alright, Yeah, fits = { speaksOfOtto }),
    TellsOttoSomething(Okay, GotIt, MmHm, Gotcha, Right, fits = { true }),
    ;

    val sounds: List<AckSound> get() = fitting.toList()

    companion object {
        fun of(said: String): AckChoice {
            val turn = SaidTurn(said)
            return entries.first { it.fits(turn) }
        }
    }
}

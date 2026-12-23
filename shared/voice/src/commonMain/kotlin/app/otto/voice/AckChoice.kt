package app.otto.voice

internal enum class AckChoice(private vararg val sounds: ClipKind, val filler: Boolean = true, private val fits: SaidTurn.() -> Boolean) {
    SaidNothingYet(fits = { onlyHesitates }),
    SomeoneIsHurtOrGone(filler = false, fits = { someoneIsHurtOrGone }),
    CallsOut(fits = { isSmallTalk }),
    WantsItAgain(fits = { UserCues.asksToRepeat(words) }),
    SpeaksOfDrivingOn(ClipKind.QuestionAck, fits = { speaksOfDrivingOn }),
    NamesADanger(ClipKind.NotedAck, fits = { namesADanger }),
    AsksOttoToDoSomething(ClipKind.NotedAck, fits = { asksForAnAction }),
    AsksAQuestion(ClipKind.QuestionAck, fits = { asksAQuestion }),
    ThanksOrLeaves(fits = { thanksOrLeaves }),
    HasMoreToSay(ClipKind.Ack, fits = { trailsOff }),
    FedUpWithOtto(ClipKind.NotedAck, fits = { UserCues.FrustratedWords.namedIn(words) }),
    HasBadNews(ClipKind.UpsetAck, fits = { hasBadNews && !speaksOfOtto }),
    SaysNoOrLittle(ClipKind.NotedAck, fits = { saysNo || isAWordOrTwo }),
    TellsOttoSomething(ClipKind.Ack, ClipKind.NotedAck, fits = { true }),
    ;

    val kinds: List<ClipKind> get() = sounds.toList()

    companion object {
        fun of(said: String): AckChoice {
            val turn = SaidTurn(said)
            return entries.first { it.fits(turn) }
        }
    }
}

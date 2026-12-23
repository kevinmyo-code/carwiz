package app.otto.voice

internal enum class AckChoice(private vararg val kinds: ClipKind, private val fits: SaidTurn.() -> Boolean) {
    SaidNothingYet(fits = { onlyHesitates }),
    SomeoneIsHurtOrGone(fits = { someoneIsHurtOrGone }),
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

    companion object {
        fun kindsFor(said: String): List<ClipKind> {
            val turn = SaidTurn(said)
            return entries.first { it.fits(turn) }.kinds.toList()
        }
    }
}

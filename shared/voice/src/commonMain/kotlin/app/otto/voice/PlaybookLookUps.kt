package app.otto.voice

internal class PlaybookLookUps(private val tools: CarTools, private val issues: KnownIssues, private val timer: TurnTimer, private val cards: CallCards) {
    fun ahead(cue: UserCue?, said: String, before: List<ModelMessage>) = PlaybooksAhead(PlaybookCalls.due(cue, said, before, tools.car())) { call ->
        val started = timer.stopwatch()
        PlaybooksAhead.LookedUp(call, timer.within(VendorWait.Tool) { tools.run(call, issues) }, started.elapsedNow())
    }

    suspend fun told(ahead: PlaybooksAhead): List<ModelMessage> {
        ahead.lookedUp().forEach { found ->
            timer.toolCalled(found.call)
            timer.toolRan(found.call.name, found.took)
            found.answer.cards.forEach { cards.toolShowed(it, tools.cardOwner()) }
            timer.toolAnswered(found.call.name, found.answer.told)
        }
        return ahead.messages()
    }
}

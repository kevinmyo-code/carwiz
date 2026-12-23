package app.otto.voice

internal class LookAhead(private val tools: CarTools, private val issues: KnownIssues, private val timer: TurnTimer, private val cards: CallCards) {
    fun ahead(cue: UserCue?, said: String, before: List<ModelMessage>) = LookUpsAhead(PlaybookCalls.due(cue, said, before, tools.car())) { call ->
        val started = timer.stopwatch()
        LookUpsAhead.LookedUp(call, timer.within(VendorWait.Tool) { tools.run(call, issues) }, started.elapsedNow())
    }

    suspend fun told(ahead: LookUpsAhead): List<ModelMessage> {
        ahead.lookedUp().forEach { found ->
            timer.toolCalled(found.call)
            timer.toolRan(found.call.name, found.took)
            found.answer.cards.forEach { cards.toolShowed(it, tools.cardOwner()) }
            timer.toolAnswered(found.call.name, found.answer.told)
        }
        return ahead.messages()
    }
}

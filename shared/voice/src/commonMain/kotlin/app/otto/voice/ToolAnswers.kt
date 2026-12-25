package app.otto.voice

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.isActive

class ToolAnswers(
    private val tools: CarTools,
    private val issues: KnownIssues,
    private val timer: TurnTimer,
    private val consult: ConsultTool,
    private val feedback: FeedbackTool,
    private val watch: DriveCallWatch,
    private val cards: CallCards,
    private val asking: AskingTools,
) {
    class Answering(val outcome: Deferred<ToolOutcome>, val consult: RunningConsult? = null)

    class RunningConsult {
        var finished = false
    }

    fun start(scope: CoroutineScope, call: ModelEvent.ToolCall, ottoSpoke: Boolean, userTurns: Int, userSaid: String?, conversation: List<ModelMessage>): Answering {
        timer.toolCalled(call)
        return when (OttoTool.entries.firstOrNull { it.toolName == call.name }?.route) {
            ToolRoute.Consult -> scope.consultAnswering(call, ottoSpoke, userTurns, userSaid, conversation)
            ToolRoute.Feedback -> Answering(CompletableDeferred(feedback.admit(call, userTurns, userSaid)))
            ToolRoute.WatchDrive -> Answering(CompletableDeferred(ToolOutcome.Told(watch.answer(call.arguments))))
            ToolRoute.ClearCodes -> Answering(scope.async { answerOf(call, VendorWait.Tool) { asking.clearCodes.admit() } })
            ToolRoute.DeleteService -> Answering(scope.async { outcomeOf(changing(call) { asking.deleteService.answer(call.arguments, userTurns, userSaid) }) })
            ToolRoute.SetServiceInterval -> Answering(scope.async { outcomeOf(changing(call) { asking.setInterval.answer(call.arguments, userTurns, userSaid) }) })
            ToolRoute.ManageCar -> Answering(scope.async { outcomeOf(changing(call) { asking.manageCar.answer(call.arguments, userTurns, userSaid) }) })
            ToolRoute.ControlApp -> Answering(scope.async { answerOf(call, VendorWait.Tool) { asking.control.answer(call.arguments, userTurns, userSaid) } })
            ToolRoute.Forget -> Answering(scope.async { outcomeOf(answerOf(call, VendorWait.Tool) { asking.forget.answer(call.arguments, userTurns, userSaid) }) })
            is ToolRoute.OnCar, null -> SaidYear.checked(call, conversation.filterIsInstance<ModelMessage.UserSaid>().map { it.text }, tools.car()).let { year ->
                scope.onCar(year, userSaid, PhotoOdometer.held(year.call)?.takeIf { conversation.any { it is ModelMessage.UserShowed } })
            }
        }
    }

    private fun CoroutineScope.onCar(checked: YearChecked, userSaid: String?, held: PhotoOdometer?): Answering = Answering(
        async {
            val answer = changing(checked.call) { tools.run(held?.rest ?: checked.call, issues) }.noted(checked.note)
            cards.toolRan(checked.call, tools.live(), userSaid.orEmpty())
            held?.let { ToolOutcome.Told("${answer.told} ${it.told}") } ?: outcomeOf(answer)
        },
    )

    private suspend fun changing(call: ModelEvent.ToolCall, run: suspend () -> ToolAnswer): ToolAnswer {
        val before = tools.onCall()
        val answer = answerOf(call, VendorWait.Tool, run)
        val after = tools.onCall()
        val tool = OttoTool.entries.firstOrNull { it.toolName == call.name }
        val shown = if (CarCards.fits(tool, before, after)) answer.cards else emptyList()
        (listOfNotNull(CarCards.changed(tool, before, after, tools.units())) + shown).forEach { cards.toolShowed(it, after.owner) }
        return answer
    }

    private fun CoroutineScope.consultAnswering(call: ModelEvent.ToolCall, ottoSpoke: Boolean, userTurns: Int, userSaid: String?, conversation: List<ModelMessage>): Answering =
        when (val gate = consult.admit(ottoSpoke, userTurns, userSaid, conversation)) {
            is ConsultGate.Eligible -> consulting(call, gate.why, conversation)
            is ConsultGate.OfferInstead -> Answering(CompletableDeferred(ToolOutcome.Offer(gate.ground)))
            is ConsultGate.Refused -> Answering(CompletableDeferred(ToolOutcome.Told(gate.reason.told)))
        }

    private fun showCards(outcome: ToolOutcome) {
        if (outcome is ToolOutcome.Told) outcome.cards.forEach { cards.toolShowed(it, tools.cardOwner()) }
    }

    private fun outcomeOf(answer: ToolAnswer): ToolOutcome = when (answer) {
        is ToolAnswer.Told -> ToolOutcome.Told(answer.told)
        is ToolAnswer.Saved -> ToolOutcome.Saved(answer.told, answer.save)
    }

    private fun CoroutineScope.consulting(call: ModelEvent.ToolCall, why: ConsultWhy, conversation: List<ModelMessage>): Answering {
        val running = RunningConsult()
        val outcome = async {
            try {
                answerOf(call, VendorWait.Consult) { consult.run(call, why, conversation) }.also(::showCards)
            } finally {
                running.finished = isActive
            }
        }
        return Answering(outcome, running)
    }

    private suspend fun <T : Any> answerOf(call: ModelEvent.ToolCall, wait: VendorWait, run: suspend () -> T): T {
        val started = timer.stopwatch()
        val result = timer.within(wait) { run() }
        issues.want(tools.car())
        timer.toolRan(call.name, started)
        return result
    }
}

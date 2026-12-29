package app.otto.voice

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async

internal class ConfirmedActions(private val tools: CarTools, private val cards: CallCards, private val background: BackgroundTools, private val conversation: MutableList<ModelMessage>) {
    private var told: Told? = null

    fun start(turn: CoroutineScope, yes: AnsweredYes, userSaid: String?): Action {
        val owner = tools.cardOwner()
        val waiting = ConversationTidy.underWay(yes.question, conversation)
        yes.card?.let(cards::reportShown)
        val outcome = background.scopeOr(turn).async {
            val settled = try {
                yes.run()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failed: Exception) {
                ConversationTidy.settle(waiting, OttoBrief.TOOL_GAVE_NO_ANSWER, conversation)
                throw failed
            }
            ConversationTidy.settle(waiting, settled.result, conversation)
            show(settled, owner)
            settled
        }
        return Action(yes.tool.toolName, userSaid, tools.car().name, outcome)
    }

    fun tells(action: Action, from: Int) {
        told = Told(action, from)
    }

    fun outlivesTurn(action: Action) = background.leave(action.tool, action.asked, action.car, action.outcome)

    fun turnStarted(lastHeard: HeardThisTurn) {
        told?.takeIf { lastHeard.stoppedBefore(it.from) }?.let { outlivesTurn(it.action) }
        told = null
    }

    private fun show(settled: Settled, owner: CardOwner) {
        settled.report?.let(cards::reportSettled)
        settled.cleared?.takeIf { tools.cardOwner() == owner }?.let { cards.codesCleared(it, owner) }
    }

    class Action(val tool: String, val asked: String?, val car: String?, val outcome: Deferred<Settled>)

    private class Told(val action: Action, val from: Int)
}

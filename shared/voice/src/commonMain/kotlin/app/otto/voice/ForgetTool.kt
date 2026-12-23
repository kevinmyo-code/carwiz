package app.otto.voice

import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class ForgetTool(private val desk: ForgetDesk, private val zone: () -> TimeZone, private val log: VoiceLog) {
    private sealed interface Step {
        val yes: PlainYes

        data object AllNotes : Step {
            override val yes get() = PlainYes.ForgetAll
        }

        data object AllCalls : Step {
            override val yes get() = PlainYes.DeleteCalls
        }

        data class OneCall(val started: Instant) : Step {
            override val yes get() = PlainYes.DeleteCalls
        }
    }

    private data class Asked(val step: Step, val turn: Int)

    private var asked: Asked? = null
    private var notes: List<SavedNote> = emptyList()
    private var calls: List<SavedCall> = emptyList()
    private var forgotten: Forgotten? = null

    suspend fun answer(arguments: Map<String, String>, turn: Int, userSaid: String?): ToolAnswer {
        val target = ForgetArguments.target(arguments) ?: return ToolAnswer.Told(ForgetWords.NO_ACTION)
        val number = ForgetArguments.number(arguments)
        return ToolAnswer.Told(
            when (target) {
                ForgetTarget.Note -> notes.numbered(number)?.let { forget(it) } ?: listNotes()
                ForgetTarget.AllNotes -> forgetAll(turn, userSaid)
                ForgetTarget.PastCall -> calls.numbered(number)?.let { delete(it, turn, userSaid) } ?: listCalls()
                ForgetTarget.AllPastCalls -> deleteAll(turn, userSaid)
                ForgetTarget.PutBack -> putBack()
            },
        )
    }

    fun interrupted() {
        if (asked == null) return
        asked = null
        log.write("forget voided")
    }

    private suspend fun listNotes(): String {
        val found = desk.notes() ?: return ForgetWords.NOTES_UNREADABLE
        notes = found.take(ForgetWords.MOST_LISTED)
        return if (found.isEmpty()) ForgetWords.NO_NOTES else ForgetWords.notes(found)
    }

    private suspend fun listCalls(): String {
        val found = desk.calls() ?: return ForgetWords.CALLS_UNREADABLE
        calls = found.take(ForgetWords.MOST_LISTED)
        return if (found.isEmpty()) ForgetWords.NO_CALLS else ForgetWords.calls(found, zone())
    }

    private suspend fun forget(note: SavedNote): String = when (val outcome = desk.forget(note.item)) {
        is Forgetting.Forgot -> {
            forgotten = outcome.undo
            log.write("forget note done")
            ForgetWords.forgot(note)
        }
        Forgetting.NothingThere -> ForgetWords.ALREADY_GONE
        Forgetting.Failed -> ForgetWords.NOT_CHANGED
    }

    private suspend fun putBack(): String {
        val note = forgotten ?: return ForgetWords.NOTHING_TO_PUT_BACK
        if (!desk.putBack(note)) return ForgetWords.NOT_CHANGED
        forgotten = null
        return ForgetWords.PUT_BACK
    }

    private suspend fun forgetAll(turn: Int, userSaid: String?): String {
        if (!agreed(Step.AllNotes, turn, userSaid)) return ForgetWords.FORGET_ALL_ASK
        if (!desk.forgetEverything()) return ForgetWords.NOT_CHANGED
        forgotten = null
        return ForgetWords.FORGOT_ALL
    }

    private suspend fun delete(call: SavedCall, turn: Int, userSaid: String?): String {
        if (!agreed(Step.OneCall(call.started), turn, userSaid)) return ForgetWords.deleteAsk(call, zone())
        return ForgetWords.deleted(desk.deleteCall(call.started), ForgetWords.named(call, zone()))
    }

    private suspend fun deleteAll(turn: Int, userSaid: String?): String {
        if (!agreed(Step.AllCalls, turn, userSaid)) return ForgetWords.DELETE_ALL_ASK
        forgotten = null
        return ForgetWords.deleted(desk.deleteAllCalls(), "every past call")
    }

    private fun agreed(step: Step, turn: Int, userSaid: String?): Boolean {
        val yes = asked == Asked(step, turn - 1) && step.yes.heard(userSaid)
        asked = if (yes) null else Asked(step, turn)
        log.write("forget ${step::class.simpleName} ${if (yes) "agreed" else "asked"}")
        return yes
    }

    private fun <T> List<T>.numbered(number: Int?): T? = number?.let { getOrNull(it - 1) }
}

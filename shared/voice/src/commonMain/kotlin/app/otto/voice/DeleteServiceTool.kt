package app.otto.voice

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone

class DeleteServiceTool(private val tools: CarTools, private val zone: () -> TimeZone, private val log: VoiceLog) {
    private val oneDelete = Mutex()
    private val questions = OpenQuestions<NumberedEntry>()

    suspend fun answer(arguments: Map<String, String>, turn: Int, userSaid: String?): ToolAnswer {
        val number = when (val heard = ServiceArguments.entry(arguments)) {
            is HeardEntry.NotUnderstood -> return ToolAnswer.Told("Nothing was deleted. ${LogbookWords.notUnderstood(heard.parts)}")
            is HeardEntry.Number -> heard.number
        }
        return oneDelete.withLock { answer(number, turn, PlainYes.DeleteService.heard(userSaid)) }
    }

    fun interrupted() {
        if (questions.voided().isNotEmpty()) log.write("delete_service voided")
    }

    private suspend fun answer(number: Int, turn: Int, yes: Boolean): ToolAnswer {
        val book = tools.car().ownSetup?.log
        val readBack = questions.from(turn - 1).firstOrNull { it.number == number }
        val target = readBack ?: NumberedEntry.of(book, number) ?: return ToolAnswer.Told("Nothing was deleted: ${LogbookWords.missing(book, number)}")
        return if (questions.agreed(target, turn, yes)) delete(target.placedIn(book.orEmpty())) else ask(target)
    }

    private suspend fun delete(target: NumberedEntry): ToolAnswer {
        val change = tools.deleteService(target)
        log.write("delete_service outcome=$change")
        return ToolAnswer.Told(LogbookWords.told(change, "deleted") { LogbookWords.deleted(target, tools.units(), zone()) })
    }

    private fun ask(target: NumberedEntry): ToolAnswer {
        log.write("delete_service asked")
        return ToolAnswer.Told(LogbookWords.deleteAsk(target, tools.units(), zone()))
    }
}

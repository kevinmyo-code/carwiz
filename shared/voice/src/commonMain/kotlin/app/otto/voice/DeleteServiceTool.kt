package app.otto.voice

import kotlinx.datetime.TimeZone

class DeleteServiceTool(private val tools: CarTools, private val zone: () -> TimeZone, private val log: VoiceLog) {
    private data class Asked(val target: NumberedEntry, val turn: Int)

    private var asked: Asked? = null

    suspend fun answer(arguments: Map<String, String>, turn: Int, userSaid: String?): ToolAnswer {
        val number = when (val heard = ServiceArguments.entry(arguments)) {
            is HeardEntry.NotUnderstood -> return ToolAnswer.Told("Nothing was deleted. ${LogbookWords.notUnderstood(heard.parts)}")
            is HeardEntry.Number -> heard.number
        }
        val book = tools.car().ownSetup?.log
        val target = NumberedEntry.of(book, number) ?: return ToolAnswer.Told("Nothing was deleted: ${LogbookWords.missing(book, number)}")
        val agreed = asked == Asked(target, turn - 1) && PlainYes.DeleteService.heard(userSaid)
        asked = null
        if (!agreed) return ask(Asked(target, turn))
        val change = tools.deleteService(target)
        log.write("delete_service outcome=$change")
        return ToolAnswer.Told(LogbookWords.told(change, "deleted") { LogbookWords.deleted(target, tools.units(), zone()) })
    }

    fun interrupted() {
        if (asked == null) return
        asked = null
        log.write("delete_service voided")
    }

    private fun ask(ask: Asked): ToolAnswer {
        asked = ask
        log.write("delete_service asked")
        return ToolAnswer.Told(LogbookWords.deleteAsk(ask.target, tools.units(), zone()))
    }
}

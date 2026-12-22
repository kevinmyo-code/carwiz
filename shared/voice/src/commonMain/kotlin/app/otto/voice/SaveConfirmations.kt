package app.otto.voice

import app.otto.model.CriticalDetail
import app.otto.model.DoneWhen
import app.otto.model.ServiceWork
import kotlin.random.Random

enum class ConfirmNext(val wire: String) { ModelWords("model_words"), GapQuestion("gap_question"), CloseOut("close_out"), Wait("wait"), Cut("cut") }

data class FollowUp(val words: String?, val next: ConfirmNext)

class SaveConfirmations(private val random: Random) {
    private val last = mutableMapOf<List<Any>, Any>()

    fun line(saves: List<CleanSave>, before: TurnWords): String =
        saves.flatMapIndexed { index, save -> sentences(save, opened = index == 0 && before == TurnWords.None) }.joinToString(" ")

    fun checkingTheCar(): String = pick(OttoBrief.CHECKING_THE_CAR)

    fun followUp(carBefore: CarSnapshot, carAfter: CarSnapshot): FollowUp {
        val question = if (carBefore.id != carAfter.id) GapQuestion.ask(carAfter) else GapQuestion.first(carAfter)?.let(GapQuestion::of)
        return when {
            question != null -> FollowUp(question.replaceFirstChar(Char::uppercaseChar), ConfirmNext.GapQuestion)
            GapQuestion.inSetup(carBefore) && GapQuestion.readFirst(carAfter).isEmpty() -> FollowUp(say(SaveLine.CloseOut, "", opened = false), ConfirmNext.CloseOut)
            else -> FollowUp(null, ConfirmNext.Wait)
        }
    }

    private fun sentences(save: CleanSave, opened: Boolean): List<String> = when (save) {
        is CleanSave.Details -> details(save, opened)
        is CleanSave.ServiceLogged -> listOf(say(loggedLine(save.work), serviceWords(save), opened))
        is CleanSave.ServiceSkipped -> listOf(say(SaveLine.ServiceSkipped, ServiceWords.spoken(save.item), opened))
    }

    private fun details(save: CleanSave.Details, opened: Boolean): List<String> {
        val items = SavedDetailWords.items(save)
        val lead = when {
            save.newCar -> SaveLine.FirstCar to SavedDetailWords.carName(save.details)
            items.keys == setOf(CriticalDetail.Odometer) -> SaveLine.Odometer to items.getValue(CriticalDetail.Odometer)
            items.isNotEmpty() -> SaveLine.Details to SavedDetailWords.listed(items)
            else -> null
        }
        val alsoSaved = items.filterKeys { save.newCar && it !in SavedDetailWords.nameDetails }
        return listOfNotNull(
            lead?.let { (line, fill) -> say(line, fill, opened) },
            alsoSaved.takeIf { it.isNotEmpty() }?.let { "Also saved your ${SavedDetailWords.listed(it)}." },
            save.skipped.takeIf { it.isNotEmpty() }?.let { say(SaveLine.DetailsSkipped, SavedDetailWords.skipped(it), opened && lead == null) },
        )
    }

    private fun loggedLine(work: ServiceWork): SaveLine = when (work) {
        is ServiceWork.Listed -> SaveLine.ServiceLogged
        is ServiceWork.Described -> SaveLine.WorkLogged
    }

    private fun serviceWords(save: CleanSave.ServiceLogged): String =
        "${ServiceWords.spoken(save.work)}, ${spokenWhen(save.done)}" + save.mileage?.let { ", at ${it.spoken}" }.orEmpty()

    private fun spokenWhen(done: DoneWhen): String = when (done) {
        is DoneWhen.On -> "on ${SpokenDay.of(done.day)}"
        is DoneWhen.About -> ServiceWords.toldNow(done)
    }

    private fun say(line: SaveLine, fill: String, opened: Boolean): String = pick(line.wordings).said(fill, opened)

    private fun <T : Any> pick(wordings: List<T>): T {
        val fresh = wordings.filter { it != last[wordings] }.ifEmpty { wordings }
        return fresh[random.nextInt(fresh.size)].also { last[wordings] = it }
    }
}

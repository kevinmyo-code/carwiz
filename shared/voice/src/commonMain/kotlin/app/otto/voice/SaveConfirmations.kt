package app.otto.voice

import app.otto.model.DoneWhen
import app.otto.model.EntryDetails
import kotlin.random.Random
import kotlinx.datetime.LocalDate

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
        is CleanSave.ServiceLogged -> listOf(say(SaveLine.ServiceLogged, serviceWords(save), opened))
        is CleanSave.ServiceSkipped -> listOf(say(SaveLine.ServiceSkipped, ServiceWords.spoken(save.item), opened))
    }

    private fun details(save: CleanSave.Details, opened: Boolean): List<String> {
        val car = CarSetupFacts.name(save.details)
        val rest = SavedDetailWords.besidesTheName(save)
        val lead = if (save.newCar) say(SaveLine.FirstCar, car ?: "car", opened) else readBack(listOfNotNull(car) + rest)?.let { say(SaveLine.Details, it, opened) }
        return listOfNotNull(
            lead,
            readBack(rest)?.takeIf { save.newCar }?.let { "Got the rest too: $it." },
            save.skipped.takeIf { it.isNotEmpty() }?.let { say(SaveLine.DetailsSkipped, SavedDetailWords.skipped(it), opened && lead == null) },
        )
    }

    private fun readBack(values: List<String>): String? = values.joinToString(", ").ifEmpty { null }

    private fun serviceWords(save: CleanSave.ServiceLogged): String =
        ServiceWords.words(ServiceWords.spoken(save.work), spokenWhen(save.done, save.today), save.mileage?.spoken) + detailsSaved(save.details)

    private fun detailsSaved(details: EntryDetails): String {
        val saved = listOfNotNull(details.cost?.let { "the cost" }, details.doneBy?.let { "who did it" }, details.note?.let { "the note" })
        return when (saved.size) {
            0 -> ""
            1, 2 -> saved.joinToString(" and ", ", with ")
            else -> ", with ${saved.dropLast(1).joinToString(", ")}, and ${saved.last()}"
        }
    }

    private fun spokenWhen(done: DoneWhen, today: LocalDate): String = when (done) {
        is DoneWhen.On -> "on ${SpokenDay.of(done.day, today)}"
        is DoneWhen.About -> ServiceWords.toldNow(done)
    }

    private fun say(line: SaveLine, fill: String, opened: Boolean): String = pick(line.wordings).said(fill, opened)

    private fun <T : Any> pick(wordings: List<T>): T {
        val fresh = wordings.filter { it != last[wordings] }.ifEmpty { wordings }
        return fresh[random.nextInt(fresh.size)].also { last[wordings] = it }
    }
}

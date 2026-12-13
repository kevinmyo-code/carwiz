package app.otto.voice

import app.otto.model.CriticalDetail
import app.otto.model.DoneWhen
import kotlin.random.Random

enum class ConfirmNext(val wire: String) { GapQuestion("gap_question"), Wait("wait") }

data class Confirmation(val words: String, val next: ConfirmNext)

class SaveConfirmations(private val random: Random) {
    private val last = mutableMapOf<SaveLine, Wording>()

    fun confirm(saves: List<CleanSave>, car: CarSnapshot, before: RoundWords): Confirmation {
        val said = saves.flatMapIndexed { index, save -> sentences(save, opened = index == 0 && before == RoundWords.None) }
        val question = GapQuestion.first(car)?.takeIf { before != RoundWords.Asked }?.let { GapQuestion.of(it).replaceFirstChar(Char::uppercaseChar) }
        val next = if (question == null) ConfirmNext.Wait else ConfirmNext.GapQuestion
        return Confirmation((said + listOfNotNull(question)).joinToString(" "), next)
    }

    private fun sentences(save: CleanSave, opened: Boolean): List<String> = when (save) {
        is CleanSave.Details -> details(save, opened)
        is CleanSave.ServiceLogged -> listOf(say(SaveLine.ServiceLogged, serviceWords(save), opened))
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

    private fun serviceWords(save: CleanSave.ServiceLogged): String =
        "${ServiceWords.spoken(save.item)}, ${spokenWhen(save.done)}" + save.mileage?.let { ", at ${it.spoken}" }.orEmpty()

    private fun spokenWhen(done: DoneWhen): String = when (done) {
        is DoneWhen.On -> "on ${SpokenDay.of(done.day)}"
        is DoneWhen.About -> ServiceWords.toldNow(done)
    }

    private fun say(line: SaveLine, fill: String, opened: Boolean): String = pick(line).said(fill, opened)

    private fun pick(line: SaveLine): Wording {
        val fresh = line.wordings.filter { it != last[line] }.ifEmpty { line.wordings }
        return fresh[random.nextInt(fresh.size)].also { last[line] = it }
    }
}

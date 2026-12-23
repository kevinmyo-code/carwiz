package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

sealed interface HandMemory {
    data object Saved : HandMemory

    data class Refused(val why: TextRefusal) : HandMemory

    data object Failed : HandMemory
}

enum class TextRefusal(internal val said: String) {
    Blank("blank text"),
    TooLong("text over ${MemoryGate.MOST_CHARS} characters"),
    LongNumber("a long number"),
    Vin("a VIN"),
    MacAddress("a MAC address"),
    Duplicate("a duplicate"),
}

internal sealed interface HandEdit {
    data class Made(val store: MemoryStore) : HandEdit

    data class Refused(val end: HandMemory) : HandEdit
}

internal fun MemoryStore.learnedByHand(typed: String, car: CarId?, shown: MemoryStore, now: Instant): HandEdit {
    val text = typed.trim().replace(spaces, " ")
    MemoryGate.refusal(text, shown.knownFor(car))?.let { return HandEdit.Refused(HandMemory.Refused(it)) }
    val at = momentsNoCallHas(now, emptiedAt).first { MemoryItem.Learned(handMemoryId(it)) !in forgotten }
    val id = handMemoryId(at)
    val first = MemoryHistory.learned(text, at)
    val learned = if (car == null) Remembered.AboutUser(id, text, at, setOf(at), first) else Remembered.AboutCar(id, text, at, setOf(at), car, first)
    return HandEdit.Made(copy(memories = memories + learned))
}

internal fun MemoryStore.answeredByHand(answer: ProfileAnswer, now: Instant): HandEdit {
    MemoryGate.answerRefusal(answer)?.let { return HandEdit.Refused(HandMemory.Refused(it)) }
    val at = momentsNoCallHas(now, emptiedAt, forgotten[MemoryItem.Profile(answer.slot)], profile[answer.slot]?.learned).first()
    return HandEdit.Made(copy(profile = profile + (answer.slot to ProfileTrait(answer, at))))
}

private fun MemoryStore.momentsNoCallHas(now: Instant, vararg after: Instant?): Sequence<Instant> {
    val earliest = (after.filterNotNull().map { it + 1.milliseconds } + now).max().wholeMilliseconds()
    val taken = callsItSpeaksOf() + ledger.keys
    return generateSequence(earliest) { it + 1.milliseconds }.filter { it !in taken }
}

private fun handMemoryId(at: Instant) = MemoryId("${at.toEpochMilliseconds()}-hand")

private val spaces = Regex("\\s+")

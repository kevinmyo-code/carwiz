package app.otto.voice

import app.otto.model.CarId

internal fun MemoryStore.filedBy(names: CarNames): MemoryStore = refiled { names.onPhone(names.onAccount(it)) }

internal fun MemoryStore.asOnAccount(names: CarNames): MemoryStore = refiled { CarId(names.onAccount(it)) }

internal fun MemoryPart.filedBy(names: CarNames): MemoryPart? {
    val named = car ?: return this
    val here = names.onPhone(named.value)
    return if (names.onAccount(here) == named.value) refiled { here } else null
}

private val MemoryPart.car: CarId?
    get() = when (this) {
        is MemoryPart.Fact -> memory.car
        is MemoryPart.Note -> note.car
        is MemoryPart.Trait, is MemoryPart.DeletedCall, is MemoryPart.ForgottenItem, is MemoryPart.ForgotEverything, is MemoryPart.Brought -> null
    }

private fun MemoryPart.refiled(car: (CarId) -> CarId): MemoryPart = when (this) {
    is MemoryPart.Fact -> MemoryPart.Fact(memory.refiled(car))
    is MemoryPart.Note -> MemoryPart.Note(note.refiled(car))
    is MemoryPart.Trait, is MemoryPart.DeletedCall, is MemoryPart.ForgottenItem, is MemoryPart.ForgotEverything, is MemoryPart.Brought -> this
}

private fun MemoryStore.refiled(car: (CarId) -> CarId): MemoryStore =
    copy(memories = memories.map { it.refiled(car) }, notes = notes.map { it.refiled(car) })

private fun Remembered.refiled(name: (CarId) -> CarId): Remembered = when (this) {
    is Remembered.AboutUser -> this
    is Remembered.AboutCar -> copy(car = name(car))
    is Remembered.OpenIssue -> copy(car = name(car))
}

private fun CallNote.refiled(name: (CarId) -> CarId): CallNote = copy(car = car?.let(name))

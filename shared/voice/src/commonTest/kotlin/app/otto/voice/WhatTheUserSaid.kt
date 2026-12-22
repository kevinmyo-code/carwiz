package app.otto.voice

import kotlin.test.assertEquals
import kotlin.time.Instant

class WhatTheUserSaid {
    private val spokeOf = mutableMapOf<MemoryId, MutableSet<Instant>>()
    private val answered = mutableMapOf<ProfileSlot, Instant>()
    private val noted = mutableSetOf<Instant>()
    private val deletedCalls = mutableSetOf<Instant>()
    private val forgotten = mutableMapOf<MemoryItem, Instant>()
    private var emptiedAt: Instant? = null

    fun heard(call: Instant, memory: MemoryStore) {
        memory.memories.filter { call in it.sources }.forEach { spokeOf.getOrPut(it.id, ::mutableSetOf) += call }
        memory.profile.filterValues { it.learned == call }.keys.forEach { answered[it] = call }
        noted += call
    }

    fun deleted(call: Instant) {
        deletedCalls += call
    }

    fun forgot(item: MemoryItem, at: Instant) {
        forgotten[item] = at
    }

    fun emptied(at: Instant) {
        emptiedAt = at
    }

    private fun Instant.counts(item: MemoryItem): Boolean = this !in deletedCalls && listOfNotNull(emptiedAt, forgotten[item]).all { this > it }

    private fun factsLeft(): Map<MemoryId, Set<Instant>> =
        spokeOf.mapValues { (id, calls) -> calls.filter { it.counts(MemoryItem.Learned(id)) }.toSet() }.filterValues { it.isNotEmpty() }

    private fun notesLeft(): Set<Instant> = noted.filter { MemoryItem.Note(it) !in forgotten && it.counts(MemoryItem.Note(it)) }.toSet()

    fun assertAllThere(memory: MemoryStore, what: String) {
        assertEquals(factsLeft(), memory.memories.associate { it.id to it.sources }, "the calls behind each fact, $what")
        assertEquals(notesLeft(), memory.notes.map { it.call }.toSet(), "the notes, $what")
        val answersLeft = answered.filter { (slot, call) -> call.counts(MemoryItem.Profile(slot)) }
        assertEquals(answersLeft, memory.profile.mapValues { it.value.learned }.filterKeys(answersLeft::containsKey), "the last answers, $what")
        assertNothingIsBack(memory, what)
    }

    fun assertNothingIsBack(memory: MemoryStore, what: String) {
        assertEquals(emptyList(), memory.memories.filterNot { fact -> fact.sources.all { it.counts(MemoryItem.Learned(fact.id)) } }, "facts back, $what")
        assertEquals(emptySet(), memory.notes.map { it.call }.toSet() - notesLeft(), "notes back, $what")
        assertEquals(emptyMap(), memory.profile.filterNot { (slot, trait) -> trait.learned.counts(MemoryItem.Profile(slot)) }, "answers back, $what")
    }
}

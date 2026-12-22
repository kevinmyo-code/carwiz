package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

sealed interface Remembered {
    val id: MemoryId
    val text: String
    val learned: Instant
    val sources: Set<Instant>
    val wordings: List<CallWording>

    val lastMentioned: Instant get() = sources.max()

    data class AboutUser(
        override val id: MemoryId,
        override val text: String,
        override val learned: Instant,
        override val sources: Set<Instant>,
        override val wordings: List<CallWording> = emptyList(),
    ) : Remembered

    data class AboutCar(
        override val id: MemoryId,
        override val text: String,
        override val learned: Instant,
        override val sources: Set<Instant>,
        val car: CarId,
        override val wordings: List<CallWording> = emptyList(),
    ) : Remembered

    data class OpenIssue(
        override val id: MemoryId,
        override val text: String,
        override val learned: Instant,
        override val sources: Set<Instant>,
        val car: CarId,
        val state: IssueState,
        override val wordings: List<CallWording> = emptyList(),
        val nextCallAsk: NextCallAsk? = null,
    ) : Remembered
}

sealed interface IssueState {
    data object Open : IssueState

    data class Resolved(val at: Instant) : IssueState
}

val Remembered.kind: MemoryKind
    get() = when (this) {
        is Remembered.AboutUser -> MemoryKind.AboutUser
        is Remembered.AboutCar -> MemoryKind.AboutCar
        is Remembered.OpenIssue -> MemoryKind.OpenIssue
    }

val Remembered.car: CarId?
    get() = when (this) {
        is Remembered.AboutUser -> null
        is Remembered.AboutCar -> car
        is Remembered.OpenIssue -> car
    }

internal fun <T : Remembered> List<T>.newest(most: Int): List<T> = sortedWith(newestFirst).take(most)

private val newestFirst = compareByDescending<Remembered> { it.lastMentioned }.thenBy { it.id.value }

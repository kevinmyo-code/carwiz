package app.otto.ios

import app.otto.voice.CallNote
import app.otto.voice.ForgetUndo
import app.otto.voice.IssueState
import app.otto.voice.MemoryEdits
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryPage
import app.otto.voice.MemoryShelf
import app.otto.voice.Remembered
import app.otto.voice.UnreadCall
import kotlin.time.DurationUnit
import kotlin.time.Instant

class MemoryPageView internal constructor(val shelf: MemoryShelfView, val remembers: Boolean, val failed: Boolean, val undo: UndoView?)

sealed class MemoryShelfView

object MemoryLoadingView : MemoryShelfView()

object MemoryUnreadableView : MemoryShelfView()

class MemoryKeptView internal constructor(
    val empty: Boolean,
    val aboutYou: List<MemoryRowView>,
    val cars: List<MemoryCarView>,
    val notes: List<MemoryRowView>,
    val unread: List<UnreadCallView>,
) : MemoryShelfView()

class MemoryCarView internal constructor(val key: String, val rows: List<MemoryRowView>)

class MemoryRowView internal constructor(internal val item: MemoryItem, val key: String, val text: String, val tag: MemoryTagView)

sealed class MemoryTagView

object NoMemoryTagView : MemoryTagView()

object OpenIssueTagView : MemoryTagView()

object ClosedIssueTagView : MemoryTagView()

class CallNoteTagView internal constructor(val callSeconds: Double) : MemoryTagView()

class UnreadCallView internal constructor(val key: String, val callSeconds: Double, val waiting: Boolean)

class UndoView internal constructor(internal val shown: ForgetUndo) {
    val id: Long get() = shown.id
    val shownForSeconds: Double get() = MemoryEdits.UNDO_SHOWN_FOR.toDouble(DurationUnit.SECONDS)
}

internal fun shelfView(shelf: MemoryShelf): MemoryShelfView = when (shelf) {
    MemoryShelf.Loading -> MemoryLoadingView
    MemoryShelf.Unreadable -> MemoryUnreadableView
    is MemoryShelf.Kept -> keptView(MemoryPage.of(shelf.store))
}

private fun keptView(page: MemoryPage): MemoryKeptView = MemoryKeptView(
    page.empty,
    page.aboutYou.map(::learnedRow),
    page.cars.map { MemoryCarView(it.car.value, it.memories.map(::learnedRow)) },
    page.notes.map(::noteRow),
    page.unread.map(::unreadView),
)

private fun learnedRow(memory: Remembered): MemoryRowView = MemoryRowView(MemoryItem.Learned(memory.id), memory.id.value, memory.text, issueTag(memory))

private fun issueTag(memory: Remembered): MemoryTagView = when ((memory as? Remembered.OpenIssue)?.state) {
    null -> NoMemoryTagView
    IssueState.Open -> OpenIssueTagView
    is IssueState.Resolved -> ClosedIssueTagView
}

private fun noteRow(note: CallNote): MemoryRowView = MemoryRowView(MemoryItem.Note(note.call), "note-${note.call.toEpochMilliseconds()}", note.text, CallNoteTagView(seconds(note.call)))

private fun unreadView(unread: UnreadCall): UnreadCallView = UnreadCallView("unread-${unread.call.toEpochMilliseconds()}", seconds(unread.call), unread.waiting)

private fun seconds(at: Instant): Double = at.toEpochMilliseconds() / MILLIS_PER_SECOND

private const val MILLIS_PER_SECOND = 1000.0

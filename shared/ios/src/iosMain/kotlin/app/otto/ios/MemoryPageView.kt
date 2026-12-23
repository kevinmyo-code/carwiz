package app.otto.ios

import app.otto.model.CarId
import app.otto.voice.CallNote
import app.otto.voice.ForgetUndo
import app.otto.voice.IssueState
import app.otto.voice.MemoryEdits
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryPage
import app.otto.voice.MemoryShelf
import app.otto.voice.ProfileSlot
import app.otto.voice.Remembered
import app.otto.voice.UnreadCall
import kotlin.time.DurationUnit

class MemoryPageView internal constructor(val shelf: MemoryShelfView, val userName: String?, val remembers: Boolean, val failed: Boolean, val undo: UndoView?)

sealed class MemoryShelfView

object MemoryLoadingView : MemoryShelfView()

object MemoryUnreadableView : MemoryShelfView()

class MemoryKeptView internal constructor(
    val empty: Boolean,
    val profile: List<ProfileSlotView>,
    val aboutYou: List<MemoryRowView>,
    val cars: List<MemoryCarView>,
    val notes: List<MemoryRowView>,
    val unread: List<UnreadCallView>,
) : MemoryShelfView()

class MemoryCarView internal constructor(val key: String, val name: String?, val rows: List<MemoryRowView>)

class MemoryRowView internal constructor(internal val item: MemoryItem, val key: String, val text: String, val tag: MemoryTagView)

sealed class MemoryTagView

object NoMemoryTagView : MemoryTagView()

object OpenIssueTagView : MemoryTagView()

object ClosedIssueTagView : MemoryTagView()

class CallNoteTagView internal constructor(val callSeconds: Double, val carName: String?) : MemoryTagView()

class UnreadCallView internal constructor(val key: String, val callSeconds: Double, val waiting: Boolean)

class UndoView internal constructor(internal val shown: ForgetUndo) {
    val id: Long get() = shown.id
    val shownForSeconds: Double get() = MemoryEdits.UNDO_SHOWN_FOR.toDouble(DurationUnit.SECONDS)
}

internal fun shelfView(shelf: MemoryShelf, carNames: Map<CarId, String>): MemoryShelfView = when (shelf) {
    MemoryShelf.Loading -> MemoryLoadingView
    MemoryShelf.Unreadable -> MemoryUnreadableView
    is MemoryShelf.Kept -> keptView(MemoryPage.of(shelf.store), carNames)
}

private fun keptView(page: MemoryPage, carNames: Map<CarId, String>): MemoryKeptView = MemoryKeptView(
    page.empty,
    ProfileSlot.entries.map { slot -> ProfileSlotView(slot, page.profile.firstOrNull { it.answer.slot == slot }?.answer) },
    page.aboutYou.map(::learnedRow),
    page.cars.map { MemoryCarView(it.car.value, carNames[it.car], it.memories.map(::learnedRow)) },
    page.notes.map { noteRow(it, carNames) },
    page.unread.map(::unreadView),
)

private fun learnedRow(memory: Remembered): MemoryRowView = MemoryRowView(MemoryItem.Learned(memory.id), memory.id.value, memory.text, issueTag(memory))

private fun issueTag(memory: Remembered): MemoryTagView = when ((memory as? Remembered.OpenIssue)?.state) {
    null -> NoMemoryTagView
    IssueState.Open -> OpenIssueTagView
    is IssueState.Resolved -> ClosedIssueTagView
}

private fun noteRow(note: CallNote, carNames: Map<CarId, String>): MemoryRowView =
    MemoryRowView(MemoryItem.Note(note.call), "note-${note.call.toEpochMilliseconds()}", note.text, CallNoteTagView(epochSeconds(note.call), note.car?.let(carNames::get)))

private fun unreadView(unread: UnreadCall): UnreadCallView = UnreadCallView("unread-${unread.call.toEpochMilliseconds()}", epochSeconds(unread.call), unread.waiting)

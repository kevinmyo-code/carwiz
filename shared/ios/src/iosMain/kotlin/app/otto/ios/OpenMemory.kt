package app.otto.ios

import app.otto.model.CarId
import app.otto.model.UserName
import app.otto.voice.CallMemory
import app.otto.voice.HandMemory
import app.otto.voice.MemoryEdits
import app.otto.voice.MemoryItem
import app.otto.voice.PreferredShop
import app.otto.voice.RepairBudget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class OpenMemory internal constructor(memory: CallMemory, remembers: StateFlow<Boolean>, private val garage: PhoneGarage, private val scope: CoroutineScope, onChange: (MemoryPageView) -> Unit) {
    private val edits = MemoryEdits(memory, scope)

    init {
        scope.launch {
            val shelf = combine(edits.shelf, garage.carNames, ::shelfView)
            combine(shelf, garage.userName, remembers, edits.failed, edits.undo) { kept, name, on, failed, undo ->
                MemoryPageView(kept, name, on, failed, undo?.let(::UndoView))
            }.collect { onChange(it) }
        }
    }

    fun learn(text: String, carKey: String?, onDone: (problem: String?) -> Unit) = edits.learn(text, carKey?.let(::CarId)) { onDone(problem(it)) }

    fun pick(choice: ProfileChoiceView, onDone: (problem: String?) -> Unit) = edits.answer(choice.choice) { onDone(problem(it)) }

    fun readsBudget(typed: String): Boolean = RepairBudget.typed(typed) != null

    fun saveBudget(typed: String, onDone: (problem: String?) -> Unit) {
        val budget = checkNotNull(RepairBudget.typed(typed)) { "the repair budget does not read" }
        edits.answer(budget) { onDone(problem(it)) }
    }

    fun readsShop(name: String, place: String): Boolean = PreferredShop.typed(name, place) != null

    fun saveShop(name: String, place: String, onDone: (problem: String?) -> Unit) {
        val shop = checkNotNull(PreferredShop.typed(name, place)) { "the shop has no name" }
        edits.answer(shop) { onDone(problem(it)) }
    }

    fun readsName(typed: String): Boolean = UserName.typed(typed) != null

    fun saveName(typed: String) = garage.nameUser(checkNotNull(UserName.typed(typed)) { "the name does not read" })

    fun forgetAnswer(slot: ProfileSlotView) = edits.forget(MemoryItem.Profile(slot.slot))

    fun forget(row: MemoryRowView) = edits.forget(row.item)

    fun undo(shown: UndoView) = edits.undo(shown.shown)

    fun undoGone(shown: UndoView) = edits.undoGone(shown.shown)

    fun forgetEverything() = edits.forgetEverything()

    fun close() = scope.cancel()
}

private fun problem(end: HandMemory): String? = when (end) {
    HandMemory.Saved -> null
    is HandMemory.Refused -> end.why.name
    HandMemory.Failed -> "NotSaved"
}

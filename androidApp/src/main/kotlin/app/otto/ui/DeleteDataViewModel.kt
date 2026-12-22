package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.graph.DataDeletion
import app.otto.graph.DeletionEnd
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DeleteData {
    data object Closed : DeleteData

    data class Asking(val accountKeepsCopy: Boolean, val problem: DeletionEnd.NotDone? = null) : DeleteData

    data class Deleting(val accountKeepsCopy: Boolean) : DeleteData

    data class Deleted(val end: DeletionEnd.Deleted) : DeleteData
}

class DeleteDataViewModel(private val deletion: DataDeletion) : ViewModel() {
    private val current = MutableStateFlow<DeleteData>(DeleteData.Closed)

    val state: StateFlow<DeleteData> = current.asStateFlow()

    fun ask() {
        viewModelScope.launch { current.compareAndSet(DeleteData.Closed, DeleteData.Asking(deletion.accountKeepsCopy())) }
    }

    fun delete() {
        val asking = current.value as? DeleteData.Asking ?: return
        current.value = DeleteData.Deleting(asking.accountKeepsCopy)
        viewModelScope.launch {
            current.value = when (val end = deletion.delete()) {
                is DeletionEnd.Deleted -> DeleteData.Deleted(end)
                is DeletionEnd.NotDone -> DeleteData.Asking(deletion.accountKeepsCopy(), end)
            }
        }
    }

    fun close() {
        if (current.value !is DeleteData.Deleting) current.value = DeleteData.Closed
    }
}

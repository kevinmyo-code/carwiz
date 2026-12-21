package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.privacy.DataDeletion
import app.otto.privacy.DeletionEnd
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

class DeleteDataViewModel(private val deletion: DataDeletion, private val syncedNow: () -> Boolean) : ViewModel() {
    private val current = MutableStateFlow<DeleteData>(DeleteData.Closed)

    val state: StateFlow<DeleteData> = current.asStateFlow()

    fun ask() {
        if (current.value == DeleteData.Closed) current.value = DeleteData.Asking(syncedNow())
    }

    fun delete() {
        val asking = current.value as? DeleteData.Asking ?: return
        val accountKeepsCopy = if (asking.problem is DeletionEnd.NotDone.PhoneNotCleared) asking.accountKeepsCopy else syncedNow()
        current.value = DeleteData.Deleting(accountKeepsCopy)
        viewModelScope.launch {
            current.value = when (val end = deletion.delete(accountKeepsCopy)) {
                is DeletionEnd.Deleted -> DeleteData.Deleted(end)
                is DeletionEnd.NotDone -> DeleteData.Asking(accountKeepsCopy, end)
            }
        }
    }

    fun close() {
        if (current.value !is DeleteData.Deleting) current.value = DeleteData.Closed
    }
}

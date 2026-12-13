package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.privacy.DataDeletion
import app.otto.privacy.DeletionEnd
import app.otto.privacy.ServerPart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DeleteData {
    data object Closed : DeleteData

    data class Asking(val problem: DeletionEnd.NotDone? = null) : DeleteData

    data object Deleting : DeleteData

    data class Deleted(val server: ServerPart) : DeleteData
}

class DeleteDataViewModel(private val deletion: DataDeletion) : ViewModel() {
    private val current = MutableStateFlow<DeleteData>(DeleteData.Closed)

    val state: StateFlow<DeleteData> = current.asStateFlow()

    fun ask() {
        if (current.value == DeleteData.Closed) current.value = DeleteData.Asking()
    }

    fun delete() {
        if (current.value !is DeleteData.Asking) return
        current.value = DeleteData.Deleting
        viewModelScope.launch {
            current.value = when (val end = deletion.delete()) {
                is DeletionEnd.Deleted -> DeleteData.Deleted(end.server)
                is DeletionEnd.NotDone -> DeleteData.Asking(end)
            }
        }
    }

    fun close() {
        if (current.value != DeleteData.Deleting) current.value = DeleteData.Closed
    }
}

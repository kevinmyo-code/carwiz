package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.otto.voice.DeleteOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DeleteUploads {
    data object Closed : DeleteUploads

    data class Asking(val failed: Boolean = false) : DeleteUploads

    data object Deleting : DeleteUploads

    data object Deleted : DeleteUploads

    data object DeletedWhenOnline : DeleteUploads
}

class DeleteUploadsViewModel(private val deleteUploaded: suspend () -> DeleteOutcome) : ViewModel() {
    private val current = MutableStateFlow<DeleteUploads>(DeleteUploads.Closed)

    val state: StateFlow<DeleteUploads> = current.asStateFlow()

    fun ask() {
        if (current.value == DeleteUploads.Closed) current.value = DeleteUploads.Asking()
    }

    fun delete() {
        if (current.value !is DeleteUploads.Asking) return
        current.value = DeleteUploads.Deleting
        viewModelScope.launch {
            current.value = when (deleteUploaded()) {
                DeleteOutcome.Deleted -> DeleteUploads.Deleted
                DeleteOutcome.ServerCopyLater -> DeleteUploads.DeletedWhenOnline
                DeleteOutcome.NotDeleted -> DeleteUploads.Asking(failed = true)
            }
        }
    }

    fun close() {
        if (current.value != DeleteUploads.Deleting) current.value = DeleteUploads.Closed
    }
}

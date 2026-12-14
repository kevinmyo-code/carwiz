package app.otto.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DeleteUploads {
    data object Closed : DeleteUploads

    data class Asking(val failed: Boolean = false) : DeleteUploads

    data object Deleting : DeleteUploads

    data object Deleted : DeleteUploads
}

class DeleteUploadsViewModel(private val deleteUploaded: suspend () -> Boolean) : ViewModel() {
    private val current = MutableStateFlow<DeleteUploads>(DeleteUploads.Closed)

    val state: StateFlow<DeleteUploads> = current.asStateFlow()

    fun ask() {
        if (current.value == DeleteUploads.Closed) current.value = DeleteUploads.Asking()
    }

    fun delete() {
        if (current.value !is DeleteUploads.Asking) return
        current.value = DeleteUploads.Deleting
        viewModelScope.launch { current.value = if (deleteUploaded()) DeleteUploads.Deleted else DeleteUploads.Asking(failed = true) }
    }

    fun close() {
        if (current.value != DeleteUploads.Deleting) current.value = DeleteUploads.Closed
    }
}

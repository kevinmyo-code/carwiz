package app.otto.privacy

sealed interface DeletionEnd {
    data object Deleted : DeletionEnd

    enum class NotDone : DeletionEnd { CallRunning, ServerNotReached, PhoneNotCleared }
}

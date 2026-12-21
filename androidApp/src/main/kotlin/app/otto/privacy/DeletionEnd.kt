package app.otto.privacy

enum class ServerPart { Deleted, NoInstallKnown }

sealed interface DeletionEnd {
    data class Deleted(val server: ServerPart, val oldTokenKept: Boolean = false, val accountKeepsCopy: Boolean = false) : DeletionEnd

    sealed interface NotDone : DeletionEnd {
        data object CallRunning : NotDone

        data object TokenUnreadable : NotDone

        data object ServerNotReached : NotDone

        data class PhoneNotCleared(val server: ServerPart) : NotDone
    }
}

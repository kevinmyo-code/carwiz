package app.otto.privacy

enum class ServerPart { Deleted, NoInstallKnown }

sealed interface DeletionEnd {
    data class Deleted(val server: ServerPart, val oldTokenKept: Boolean = false) : DeletionEnd

    enum class NotDone : DeletionEnd { CallRunning, TokenUnreadable, ServerNotReached, PhoneNotCleared }
}

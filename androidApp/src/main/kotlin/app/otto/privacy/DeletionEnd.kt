package app.otto.privacy

enum class ServerPart { Deleted, NoInstallKnown }

sealed interface DeletionEnd {
    data class Deleted(val server: ServerPart) : DeletionEnd

    enum class NotDone : DeletionEnd { CallRunning, ServerNotReached, PhoneNotCleared }
}

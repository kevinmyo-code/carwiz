package app.otto.ios

import app.otto.graph.DataDeletion
import app.otto.graph.DeletionEnd
import app.otto.graph.ServerPart

enum class DataDeletionOutcome {
    Deleted,
    DeletedOldTokenKept,
    DeletedOnPhone,
    CallRunning,
    TokenUnreadable,
    ServerNotReached,
    PhoneNotCleared,
    PhoneOnlyNotCleared,
}

internal fun outcomeOf(end: DeletionEnd): DataDeletionOutcome = when (end) {
    is DeletionEnd.Deleted -> when (end.server) {
        ServerPart.Deleted -> if (end.oldTokenKept) DataDeletionOutcome.DeletedOldTokenKept else DataDeletionOutcome.Deleted
        ServerPart.NoInstallKnown -> DataDeletionOutcome.DeletedOnPhone
    }
    DeletionEnd.NotDone.CallRunning -> DataDeletionOutcome.CallRunning
    DeletionEnd.NotDone.TokenUnreadable -> DataDeletionOutcome.TokenUnreadable
    DeletionEnd.NotDone.ServerNotReached -> DataDeletionOutcome.ServerNotReached
    is DeletionEnd.NotDone.PhoneNotCleared -> when (end.server) {
        ServerPart.Deleted -> DataDeletionOutcome.PhoneNotCleared
        ServerPart.NoInstallKnown -> DataDeletionOutcome.PhoneOnlyNotCleared
    }
}

internal suspend fun DataDeletion.accountKeepsCopyAfter(end: DeletionEnd): Boolean =
    if (end is DeletionEnd.Deleted) end.accountKeepsCopy else accountKeepsCopy()

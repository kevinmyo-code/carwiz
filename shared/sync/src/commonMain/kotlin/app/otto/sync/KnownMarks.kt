package app.otto.sync

import kotlinx.serialization.json.JsonPrimitive

private const val MOST_UNANSWERED = 5

internal fun startOver(account: AccountKey, seal: RecordSeal): SyncMarks =
    SyncMarks(account.account, account.id, keyCheck = seal.keyCheck, phone = randomId())

internal fun SyncMarks.pullsAfter(build: String): Long = if (signedOut || this.build != build) 0 else head

internal fun SyncMarks.knowingWhatLanded(pulledHead: Long, receipts: Parts): SyncMarks {
    val landed = unanswered.find { JsonPrimitive(it.id) == receipts[receiptKey(phone)] }
    return when {
        landed != null -> copy(seen = seen.after(landed), unanswered = emptyList())
        pulledHead > head -> copy(unanswered = emptyList())
        else -> this
    }
}

internal fun SyncMarks.signedInAgain(here: Set<String>): SyncMarks =
    copy(seen = seen.filterKeys(here::contains), phone = randomId(), unanswered = emptyList(), signedOut = false)

internal fun SyncMarks.sending(push: SentPush): SyncMarks = copy(unanswered = (unanswered + push).takeLast(MOST_UNANSWERED))

internal fun SyncMarks.answered(head: Long, push: SentPush, next: SentPush?): SyncMarks =
    copy(head = head, seen = seen.after(push), unanswered = listOfNotNull(next))

private fun Map<String, String>.after(push: SentPush): Map<String, String> {
    val next = LinkedHashMap(this)
    for ((id, digest) in push.records) if (digest == null) next -= id else next[id] = Mark.agreed(digest).wire
    return next
}

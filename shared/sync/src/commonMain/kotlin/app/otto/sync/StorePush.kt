package app.otto.sync

internal class StorePush(
    private val store: SyncedStore,
    private val server: SyncServer,
    private val seal: RecordSeal,
    private val keyId: String,
    private val lastRefusal: LastRefusal,
    private val counts: RoundCounts,
) {
    private sealed interface Sending {
        data object Done : Sending

        class Full(val marks: SyncMarks) : Sending

        data object GoAgain : Sending

        class Stopped(val end: RoundEnd) : Sending
    }

    suspend fun run(parts: Parts, marks: SyncMarks): RoundEnd? {
        val unsent = unsent(store, seal, parts, marks.seen)
        counts.tooLarge = unsent.tooLarge
        return when (val sending = send(marks, unsent.changed + unsent.deleted)) {
            Sending.Done -> RoundEnd.InStep
            is Sending.Full -> makeRoom(sending.marks, unsent.deleted)
            Sending.GoAgain -> null
            is Sending.Stopped -> sending.end
        }
    }

    private suspend fun makeRoom(marks: SyncMarks, deleted: List<UnsentRecord>): RoundEnd? {
        val waiting = deleted.filter { it.id in marks.seen }
        if (waiting.isEmpty()) return RoundEnd.Full
        return when (val sending = send(marks, waiting)) {
            is Sending.Full -> RoundEnd.Full
            is Sending.Stopped -> sending.end
            Sending.Done, Sending.GoAgain -> null
        }
    }

    private suspend fun send(from: SyncMarks, records: List<UnsentRecord>): Sending {
        val batches = batches(records)
        val pushes = batches.map { batch -> SentPush(randomId(), batch.associate { it.id to it.digest }) }
        if (pushes.isEmpty()) return Sending.Done
        if (lastRefusal.covers(from.head, batches.first())) return Sending.Full(from)
        var marks = save(from, from.sending(pushes.first())) { return it }
        for ((at, batch) in batches.withIndex()) {
            val push = pushes[at]
            val sealed = batch.map { record -> SealedRecord(record.id, record.plain?.let { seal.seal(record.id, it) }) }
            val head = when (val answer = server.push(store.name, keyId, marks.head, sealed + seal.receipt(marks.phone, push.id))) {
                SyncAnswer.Behind -> return Sending.GoAgain
                SyncAnswer.Full -> return Sending.Full(marks).also { lastRefusal.remember(marks.head, batch) }
                else -> answer.orEnd(marks) { return Sending.Stopped(it) }
            }
            counts.deleted += batch.count { it.digest == null }
            counts.sent += batch.count { it.digest != null }
            marks = save(marks, marks.answered(head, push, next = pushes.getOrNull(at + 1))) { return it }
        }
        return Sending.Done
    }

    private suspend inline fun save(from: SyncMarks, to: SyncMarks, stop: (Sending) -> Nothing): SyncMarks {
        var marksChanged = false
        val saved = store.remark { now ->
            marksChanged = now != from
            to.takeUnless { marksChanged }
        }
        if (marksChanged) stop(Sending.GoAgain)
        if (!saved) stop(Sending.Stopped(NOT_SAVED))
        return to
    }
}

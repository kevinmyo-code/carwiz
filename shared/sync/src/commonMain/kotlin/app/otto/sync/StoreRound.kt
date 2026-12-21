package app.otto.sync

internal class StoreRound(
    private val store: SyncedStore,
    private val server: SyncServer,
    private val seal: RecordSeal,
    private val account: AccountKey,
    private val build: String,
    private val refused: SyncMarks?,
    private val log: (String) -> Unit,
) {
    private class Agreed(val parts: Parts, val marks: SyncMarks)

    private sealed interface Settling {
        class Done(val agreed: Agreed) : Settling

        data object MarksChanged : Settling

        data object NotSaved : Settling
    }

    private sealed interface Sending {
        class Done(val marks: SyncMarks) : Sending

        class Full(val marks: SyncMarks) : Sending

        data object GoAgain : Sending

        class Stopped(val end: RoundEnd) : Sending
    }

    private val counts = RoundCounts()

    suspend fun run(): RoundEnd {
        val end = passes()
        if (end != RoundEnd.InStep || !counts.isQuiet) log("account sync store=${store.name.wire} outcome=${outcome(end)} $counts")
        return end
    }

    private suspend fun passes(): RoundEnd {
        repeat(MOST_PASSES) { pass()?.let { return it } }
        return RoundEnd.Failed("not in step after $MOST_PASSES passes")
    }

    private suspend fun pass(): RoundEnd? {
        val kept = store.read() ?: return NOT_READ
        val marks = kept.marks
        if (marks != null && marks.account != account.account) return RoundEnd.AnotherAccount
        val from = trusted(marks)
        val pulled = when (val pull = server.pullAll(store.name, from, marks)) {
            is Pull.Stopped -> return pull.end
            is Pull.Done -> pull
        }
        val lineIsShorter = marks != null && pulled.head < marks.head
        return when (val settling = settle(kept, if (lineIsShorter) emptyMap() else from.seen, pulled)) {
            is Settling.Done -> send(settling.agreed)
            Settling.MarksChanged -> null
            Settling.NotSaved -> NOT_SAVED
        }
    }

    private fun trusted(marks: SyncMarks?): SyncMarks = when {
        marks == null || marks == refused || marks.keyId != account.id -> SyncMarks(account.account, account.id, build, head = 0, seen = emptyMap())
        marks.build != build -> marks.copy(head = 0)
        else -> marks
    }

    private suspend fun settle(kept: KeptParts, seen: Map<String, String>, pulled: Pull.Done): Settling {
        val arrived = seal.openAll(pulled.records)
        counts.received += pulled.records.size
        counts.unreadable += arrived.unreadable.size
        fun settled(parts: Parts) = PullSettling(store, seal, parts, seen, arrived).settle()
        fun marksAfter(settled: Settled, after: Parts) = SyncMarks(account.account, account.id, build, pulled.head, settled.seenAfter(after))

        if (pulled.records.isEmpty()) {
            val marks = marksAfter(settled(kept.parts), kept.parts)
            if (marks == kept.marks) return Settling.Done(Agreed(kept.parts, marks))
        }
        var agreed: Agreed? = null
        var marksChanged = false
        val saved = store.update(Arriving(arrived.live) { onAccount(it, seen, arrived) }) { now ->
            marksChanged = now.marks != kept.marks
            if (marksChanged) return@update null
            val settled = settled(now.parts)
            PartsChange(settled.put, settled.remove) { after -> marksAfter(settled, after).also { agreed = Agreed(after, it) } }
        }
        return when {
            marksChanged -> Settling.MarksChanged
            !saved -> Settling.NotSaved
            else -> Settling.Done(checkNotNull(agreed) { "the store saved a change and never asked for its marks" })
        }
    }

    private fun onAccount(key: PartKey, seen: Map<String, String>, arrived: Arrived): Boolean {
        val id = seal.id(key)
        return key in arrived.live || id in arrived.unreadable || (seen[id] ?: Mark.Offered.wire) != Mark.Offered.wire
    }

    private suspend fun send(agreed: Agreed): RoundEnd? {
        val unsent = unsent(store, seal, agreed.parts, agreed.marks.seen)
        counts.tooLarge = unsent.tooLarge
        return when (val sending = push(agreed.marks, unsent.changed + unsent.deleted)) {
            is Sending.Done -> RoundEnd.InStep
            is Sending.Full -> makeRoom(sending.marks, unsent.deleted)
            Sending.GoAgain -> null
            is Sending.Stopped -> sending.end
        }
    }

    private suspend fun makeRoom(marks: SyncMarks, deleted: List<UnsentRecord>): RoundEnd? {
        val waiting = deleted.filter { it.id in marks.seen }
        if (waiting.isEmpty()) return RoundEnd.Full
        return when (val sending = push(marks, waiting)) {
            is Sending.Full -> RoundEnd.Full
            is Sending.Stopped -> sending.end
            is Sending.Done, Sending.GoAgain -> null
        }
    }

    private suspend fun push(from: SyncMarks, records: List<UnsentRecord>): Sending {
        var marks = from
        for (batch in batches(records)) {
            val sealed = batch.map { record -> SealedRecord(record.id, record.plain?.let { seal.seal(record.id, it) }) }
            val head = when (val answer = server.push(store.name, account.id, marks.head, sealed)) {
                SyncAnswer.Behind -> return Sending.GoAgain
                SyncAnswer.Full -> return Sending.Full(marks)
                else -> answer.orEnd(marks) { return Sending.Stopped(it) }
            }
            counts.deleted += batch.count { it.digest == null }
            counts.sent += batch.count { it.digest != null }
            val accepted = marks.copy(head = head, seen = marks.seen.afterSending(batch))
            var marksChanged = false
            val saved = store.update(Arriving.Nothing) { now ->
                marksChanged = now.marks != marks
                if (marksChanged) null else PartsChange(emptyMap(), emptySet()) { accepted }
            }
            if (marksChanged) return Sending.GoAgain
            if (!saved) return Sending.Stopped(NOT_SAVED)
            marks = accepted
        }
        return Sending.Done(marks)
    }

    private fun Map<String, String>.afterSending(batch: List<UnsentRecord>): Map<String, String> {
        val next = LinkedHashMap(this)
        for (record in batch) if (record.digest == null) next -= record.id else next[record.id] = Mark.agreed(record.digest).wire
        return next
    }

    private companion object {
        const val MOST_PASSES = 5
        val NOT_READ = RoundEnd.Failed("the store could not be read")
        val NOT_SAVED = RoundEnd.Failed("the store could not be saved")
    }
}

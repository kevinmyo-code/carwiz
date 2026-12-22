package app.otto.sync

internal class StoreRound(
    private val store: SyncedStore,
    private val server: SyncServer,
    private val seal: RecordSeal,
    private val account: AccountKey,
    private val build: String,
    private val refused: SyncMarks?,
    lastRefusal: LastRefusal,
    private val log: (String) -> Unit,
) {
    private sealed interface Settling {
        class Done(val parts: Parts, val marks: SyncMarks) : Settling

        data object MarksChanged : Settling

        data object NotSaved : Settling
    }

    private val counts = RoundCounts()
    private val push = StorePush(store, server, seal, account.id, lastRefusal, counts)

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
        if (marks != null && marks.keyId == account.id && marks.keyCheck != seal.keyCheck) return RoundEnd.WrongKey
        val trusted = marks?.takeIf { it != refused && it.keyId == account.id } ?: startOver(account, seal)
        val pulled = when (val pull = server.pullAll(store.name, account.id, trusted.pullsAfter(build), marks)) {
            is Pull.Stopped -> return pull.end
            is Pull.Done -> pull
        }
        val arrived = seal.openAll(pulled.records)
        counts.received += pulled.records.size - arrived.receipts.size
        counts.unreadable += arrived.unreadable.size
        val lineIsShorter = pulled.head < trusted.head
        val known = if (lineIsShorter) startOver(account, seal) else trusted.knowingWhatLanded(pulled.head, arrived.receipts)
        val settling = if (known.signedOut) settleAfterSignIn(kept, known, pulled.head, arrived) { return it } else settle(kept, known, pulled.head, arrived)
        return when (settling) {
            is Settling.Done -> push.run(settling.parts, settling.marks)
            Settling.MarksChanged -> null
            Settling.NotSaved -> NOT_SAVED
        }
    }

    private suspend inline fun settleAfterSignIn(kept: KeptParts, known: SyncMarks, head: Long, arrived: Arrived, stop: (RoundEnd?) -> Nothing): Settling {
        val again = known.signedInAgain(here = kept.parts.keys.mapTo(HashSet(), seal::id))
        val newHead = if (known.unanswered.isEmpty()) head else outrunOldPushes(again.phone, head, kept.marks, stop)
        return settle(kept, again, newHead, arrived)
    }

    private suspend inline fun outrunOldPushes(phone: String, head: Long, marks: SyncMarks?, stop: (RoundEnd?) -> Nothing): Long =
        when (val answer = server.push(store.name, account.id, head, listOf(seal.noReceipt(phone)))) {
            SyncAnswer.Behind -> stop(null)
            SyncAnswer.Full -> head
            else -> answer.orEnd(marks) { stop(it) }
        }

    private suspend fun settle(kept: KeptParts, known: SyncMarks, head: Long, arrived: Arrived): Settling {
        fun settled(parts: Parts) = PullSettling(store, seal, parts, known.seen, arrived).settle()
        fun marksAfter(settled: Settled, after: Parts) = known.copy(build = build, head = head, seen = settled.seenAfter(after))

        if (arrived.isEmpty) {
            val marks = marksAfter(settled(kept.parts), kept.parts)
            if (marks == kept.marks) return Settling.Done(kept.parts, marks)
        }
        var done: Settling.Done? = null
        var marksChanged = false
        val saved = store.update(Arriving(arrived.live) { onAccount(it, known.seen, arrived) }) { now ->
            marksChanged = now.marks != kept.marks
            if (marksChanged) return@update null
            val settled = settled(now.parts)
            PartsChange(settled.put, settled.remove) { after -> marksAfter(settled, after).also { done = Settling.Done(after, it) } }
        }
        return when {
            marksChanged -> Settling.MarksChanged
            !saved -> Settling.NotSaved
            else -> checkNotNull(done) { "the store saved a change and never asked for its marks" }
        }
    }

    private fun onAccount(key: PartKey, seen: Map<String, String>, arrived: Arrived): Boolean {
        val id = seal.id(key)
        return key in arrived.live || id in arrived.unreadable || id in seen
    }

    private companion object {
        const val MOST_PASSES = 5
    }
}

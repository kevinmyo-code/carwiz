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
        if (lineIsShorter) server.pull(store.name, account.id, trusted.head).orEnd(marks) { return it }
        val known = if (lineIsShorter) startOver(account, seal) else trusted.knowingWhatLanded(pulled.head, arrived.receipts)
        val settling = if (known.signedOut) settleAfterSignIn(kept, known, pulled.head, arrived) { return it } else settle(marks, known, pulled.head, arrived)
        return when (settling) {
            is Settling.Done -> push.run(settling.parts, settling.marks)
            Settling.MarksChanged -> null
            Settling.NotSaved -> NOT_SAVED
        }
    }

    private suspend inline fun settleAfterSignIn(kept: KeptParts, known: SyncMarks, head: Long, arrived: Arrived, stop: (RoundEnd?) -> Nothing): Settling {
        val again = known.signedInAgain(here = kept.parts.keys.mapTo(HashSet(), seal::id))
        val newHead = if (known.unanswered.isEmpty()) head else outrunOldPushes(again.phone, head, kept.marks, stop)
        return settle(kept.marks, again, newHead, arrived)
    }

    private suspend inline fun outrunOldPushes(phone: String, head: Long, marks: SyncMarks?, stop: (RoundEnd?) -> Nothing): Long =
        when (val answer = server.push(store.name, account.id, head, listOf(seal.noReceipt(phone)))) {
            SyncAnswer.Behind -> stop(null)
            SyncAnswer.Full -> head
            else -> answer.orEnd(marks) { stop(it) }
        }

    private suspend fun settle(before: SyncMarks?, known: SyncMarks, head: Long, arrived: Arrived): Settling {
        var marksChanged = false
        val kept = store.update(Arriving(arrived.live) { onAccount(it, known.seen, arrived) }) { now ->
            marksChanged = now.marks != before
            if (marksChanged) return@update null
            val settled = PullSettling(store, seal, now.parts, known.seen, arrived).settle()
            PartsChange(settled.put, settled.remove) { placed -> known.copy(build = build, head = head, seen = settled.seenAfter(placed)) }
        }
        return when {
            marksChanged -> Settling.MarksChanged
            kept == null -> Settling.NotSaved
            else -> Settling.Done(kept.parts, checkNotNull(kept.marks) { "the store kept what arrived without its marks" })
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

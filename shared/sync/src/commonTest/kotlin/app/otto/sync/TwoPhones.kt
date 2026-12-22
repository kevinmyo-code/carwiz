package app.otto.sync

import kotlin.test.assertEquals

abstract class TwoPhones {
    val server = FakeSyncServer(pageRecords = 3)
    val log = mutableListOf<String>()

    inner class Phone(var build: String = "build-1", val store: FakeStore = FakeStore()) {
        private var round = started()

        private fun started() = AccountRound(listOf(store), server, FakeCipher(), build) { log += it }

        fun restart(build: String = this.build) {
            this.build = build
            round = started()
        }

        internal suspend fun sync(): RoundEnd = round.run()

        suspend fun signsOut() {
            round.markSignedOut()
            round.forgetKey()
        }

        suspend fun waiting() = round.waiting()

        fun add(keys: List<PartKey>) = keys.forEach { store.edit(it, text(it.names.joinToString())) }
    }

    val here = Phone()
    val there = Phone()

    val car = partKey("car", "1")
    val scans = List(8) { partKey("car", "1", "scan", "$it") }
    val fact = partKey("fact", "1")

    suspend fun Phone.syncs() = assertEquals(RoundEnd.InStep, sync())

    fun assertSame() = assertEquals(here.store.parts, there.store.parts)

    fun loseOneAnswer(to: String) {
        var lost = false
        server.beforeAnswer = { request -> SyncAnswer.Failed("lost").takeIf { request == to && !lost }.also { if (it != null) lost = true } }
    }
}

package app.otto.sync

internal class LastRefusal {
    private var refused: Pair<Long, Map<String, String?>>? = null

    fun covers(head: Long, batch: List<UnsentRecord>): Boolean = refused == head to batch.digests()

    fun remember(head: Long, batch: List<UnsentRecord>) {
        refused = head to batch.digests()
    }

    private fun List<UnsentRecord>.digests(): Map<String, String?> = associate { it.id to it.digest }
}

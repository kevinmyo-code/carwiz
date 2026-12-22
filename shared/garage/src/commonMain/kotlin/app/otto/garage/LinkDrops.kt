package app.otto.garage

import app.otto.obd.LinkEnd
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

data class LinkDrop(val at: Instant, val end: LinkEnd, val nextTryFailed: ScanProblem? = null, val backAt: Instant? = null)

class LinkDrops(private val now: () -> Instant) {
    private data class OfAdapter(val address: String, val drops: List<LinkDrop>)

    private val kept = MutableStateFlow<OfAdapter?>(null)

    val all: List<LinkDrop> get() = kept.value?.drops.orEmpty()

    internal fun connected(adapter: NearbyAdapter) = kept.update { was ->
        if (was?.address == adapter.address) was.copy(drops = was.drops.whileAway { it.copy(backAt = now()) }) else OfAdapter(adapter.address, emptyList())
    }

    internal fun dropped(adapter: NearbyAdapter, end: LinkEnd) = kept.update { was ->
        OfAdapter(adapter.address, (was.dropsOf(adapter) + LinkDrop(now(), end)).takeLast(KEPT))
    }

    internal fun tryFailed(adapter: NearbyAdapter, problem: ScanProblem) = kept.update { was ->
        if (was?.address == adapter.address) was.copy(drops = was.drops.whileAway { it.copy(nextTryFailed = it.nextTryFailed ?: problem) }) else was
    }

    internal fun forget() {
        kept.value = null
    }

    private fun OfAdapter?.dropsOf(adapter: NearbyAdapter) = this?.takeIf { it.address == adapter.address }?.drops.orEmpty()

    private fun List<LinkDrop>.whileAway(change: (LinkDrop) -> LinkDrop): List<LinkDrop> {
        val last = lastOrNull()?.takeIf { it.backAt == null } ?: return this
        return dropLast(1) + change(last)
    }

    internal companion object {
        const val KEPT = 10
    }
}

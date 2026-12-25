package app.otto.garage

import app.otto.model.CarId

internal data class DongleRead(val adapter: NearbyAdapter?, val car: CarId, val standsBy: Boolean = true) {
    fun isOf(other: NearbyAdapter?): Boolean = adapter.isSameAs(other)
}

internal fun NearbyAdapter?.isSameAs(other: NearbyAdapter?): Boolean = this?.address?.uppercase() == other?.address?.uppercase()

internal fun List<DongleRead>.carOf(adapter: NearbyAdapter?): CarId? = lastOrNull { it.isOf(adapter) }?.car

internal fun List<DongleRead>.reading(adapter: NearbyAdapter?, car: CarId): List<DongleRead> =
    (filterNot { it.isOf(adapter) } + DongleRead(adapter, car)).takeLast(MOST_DONGLES)

internal fun List<DongleRead>.putAway(adapter: NearbyAdapter): List<DongleRead> = map { if (it.isOf(adapter)) it.copy(standsBy = false) else it }

internal fun List<DongleRead>.standingInFor(held: NearbyAdapter?): List<NearbyAdapter> =
    filter { it.standsBy && !it.isOf(held) }.mapNotNull { it.adapter }.reversed()

internal fun List<DongleRead>.pickFrom(seen: List<NearbyAdapter>, picked: CarId?, notThis: NearbyAdapter?): NearbyAdapter? {
    val open = seen.filter { !it.isSameAs(notThis) && (it.looksLikeAdapter() || carOf(it) != null) }
    val waitsForThePickedCars = any { it.car == picked && it.standsBy && !it.isOf(notThis) }
    return open.firstOrNull { picked != null && carOf(it) == picked } ?: if (waitsForThePickedCars) null else open.firstOrNull { carOf(it) == null }
}

private const val MOST_DONGLES = 5

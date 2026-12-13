package app.otto.model

import kotlin.time.Duration
import kotlin.time.Instant

data class ScanHistory<C>(
    val scans: Int,
    val first: Instant,
    val last: Instant,
    val codes: List<CodeHistory<C>>,
    val odometer: OdometerSpan?,
) {
    fun <D> withCodes(name: (C) -> D): ScanHistory<D> = ScanHistory(scans, first, last, codes.map { it.withCode(name(it.code)) }, odometer)
}

data class CodeHistory<C>(
    val code: C,
    val firstSeen: Instant,
    val lastSeen: Instant,
    val cameBack: Instant?,
    val latest: InLatestScan,
) {
    fun <D> withCode(other: D): CodeHistory<D> = CodeHistory(other, firstSeen, lastSeen, cameBack, latest)
}

sealed interface InLatestScan {
    data object Present : InLatestScan

    data object NotChecked : InLatestScan

    data class NotPresent(val since: Instant, val monitorsReset: Boolean) : InLatestScan
}

data class OdometerSpan(val first: OdometerReading, val last: OdometerReading) {
    val driven: Miles get() = Miles(last.miles.value - first.miles.value)

    val span: Duration get() = last.at - first.at
}

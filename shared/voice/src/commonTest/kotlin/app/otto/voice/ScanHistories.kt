package app.otto.voice

import app.otto.model.CodeHistory
import app.otto.model.InLatestScan
import app.otto.model.OdometerTrend
import app.otto.model.ScanHistory
import kotlin.time.Instant

fun oneScan(at: Instant, codes: List<CarCode>): ScanHistory<CarCode> =
    ScanHistory(1, at, at, codes.map { CodeHistory(it, at, at, cameBack = null, InLatestScan.Present) }, OdometerTrend.NotRead)

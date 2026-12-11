package app.otto.voice

import kotlin.time.Instant

val gtiWithACatalystCode = CarSnapshot.Scanned(
    car = "GTI",
    at = Instant.parse("2026-12-11T08:00:00Z"),
    codes = listOf(CarCode("P0420", "Catalyst efficiency below threshold, bank 1")),
    notRead = emptyList(),
)

val gtiClearAfterARepair = gtiWithACatalystCode.copy(at = Instant.parse("2026-12-11T17:30:00Z"), codes = emptyList())

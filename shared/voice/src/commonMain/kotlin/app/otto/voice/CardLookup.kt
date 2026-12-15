package app.otto.voice

internal object CardLookup {
    sealed interface Found {
        data class Card(val card: CallCard) : Found

        data class Not(val told: String) : Found
    }

    fun find(arguments: Map<String, String>, car: CarSnapshot, live: LiveWindow): Found {
        val subject = arguments[CardKind.SUBJECT_ARGUMENT]?.trim().orEmpty()
        return when (CardKind.of(arguments[CardKind.KIND_ARGUMENT])) {
            CardKind.TroubleCode -> code(subject, car)
            CardKind.LiveGauge -> gauge(subject, live)
            null -> Found.Not("No card: ${CardKind.KIND_ARGUMENT} must be ${CardKind.entries.joinToString(" or ") { it.wire }}.")
        }
    }

    private fun code(subject: String, car: CarSnapshot): Found {
        val codes = (car as? CarSnapshot.Scanned)?.codes ?: return Found.Not("No card: the car facts hold no read of this car's trouble codes.")
        val code = codes.firstOrNull { it.code.equals(subject, ignoreCase = true) }
            ?: return Found.Not("No card: $subject is not among the car's trouble codes. The car has: ${ScanFacts.codesSaid(codes)}.")
        return Found.Card(CallCard.TroubleCode(code.code, code.meaning))
    }

    private fun gauge(subject: String, live: LiveWindow): Found {
        val series = GaugeLook.series(live, subject)
            ?: return Found.Not("No card: the live data has no value named $subject. It has: ${live.series.joinToString { it.name }.ifEmpty { "none" }}.")
        return Found.Card(CallCard.Gauge(series.name, GaugeLook.of(live, series.name)))
    }
}

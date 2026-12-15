package app.otto.voice

internal object GaugeLook {
    fun series(live: LiveWindow, name: String): LiveSeries? = live.series.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }

    fun of(live: LiveWindow, name: String): GaugeReading {
        val series = series(live, name)
        val values = series?.points?.filterIsInstance<LivePoint.Value>()?.map { it.value }.orEmpty()
        if (series == null || live.state !is LiveState.Sampling || values.isEmpty()) return GaugeReading.NotRead
        val low = values.min()
        val high = values.max()
        val newest = values.last()
        val fill = if (high > low) (newest - low) / (high - low) else 1.0
        return GaugeReading.Read(series.figure(newest), series.unit, series.figure(low), series.figure(high), fill)
    }

    private fun LiveSeries.figure(value: Double): String = value.rounded(decimals, signed)
}

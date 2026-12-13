package app.otto.garage

import app.otto.model.BodyStyle
import app.otto.model.Build
import app.otto.model.Drive
import app.otto.model.Gearbox
import app.otto.model.Transmission
import kotlinx.serialization.Serializable

@Serializable
internal data class BuildRecord(
    val trim: String? = null,
    val series: String? = null,
    val body: String? = null,
    val drive: String? = null,
    val gearbox: String? = null,
    val speeds: Int? = null,
) {
    fun build(): Build? = Build(
        trim = trim,
        series = series,
        body = body?.let { named(BodyStyle.entries, it) ?: return null },
        drive = drive?.let { named(Drive.entries, it) ?: return null },
        transmission = gearbox?.let { Transmission(named(Gearbox.entries, it) ?: return null, speeds) },
    )

    companion object {
        fun of(build: Build): BuildRecord? = build.takeUnless { it == Build.None }?.let {
            BuildRecord(it.trim, it.series, it.body?.name, it.drive?.name, it.transmission?.gearbox?.name, it.transmission?.speeds)
        }
    }
}

private fun <T : Enum<T>> named(entries: List<T>, name: String): T? = entries.firstOrNull { it.name == name }

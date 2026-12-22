package app.otto.garage

import app.otto.model.BodyStyle
import app.otto.model.Build
import app.otto.model.Cab
import app.otto.model.Drive
import app.otto.model.EngineForm
import app.otto.model.Gearbox
import app.otto.model.Plant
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
    val plant: PlantRecord? = null,
    val horsepower: Int? = null,
    val cab: String? = null,
    val engineForm: String? = null,
) {
    fun build(): Build? = Build(
        trim = trim,
        series = series,
        body = body?.let { named(BodyStyle.entries, it) ?: return null },
        drive = drive?.let { named(Drive.entries, it) ?: return null },
        transmission = gearbox?.let { Transmission(named(Gearbox.entries, it) ?: return null, speeds) },
        plant = plant?.let { it.plant() ?: return null },
        horsepower = horsepower,
        cab = cab?.let { named(Cab.entries, it) ?: return null },
        engineForm = engineForm?.let { named(EngineForm.entries, it) ?: return null },
    )

    companion object {
        fun of(build: Build): BuildRecord? = build.takeUnless { it == Build.None }?.let {
            BuildRecord(
                trim = it.trim,
                series = it.series,
                body = it.body?.name,
                drive = it.drive?.name,
                gearbox = it.transmission?.gearbox?.name,
                speeds = it.transmission?.speeds,
                plant = it.plant?.let(PlantRecord::of),
                horsepower = it.horsepower,
                cab = it.cab?.name,
                engineForm = it.engineForm?.name,
            )
        }
    }
}

@Serializable
internal data class PlantRecord(val city: String? = null, val state: String? = null, val country: String? = null) {
    fun plant(): Plant? = if (city == null && state == null && country == null) null else Plant(city, state, country)

    companion object {
        fun of(plant: Plant) = PlantRecord(plant.city, plant.state, plant.country)
    }
}

private fun <T : Enum<T>> named(entries: List<T>, name: String): T? = entries.firstOrNull { it.name == name }

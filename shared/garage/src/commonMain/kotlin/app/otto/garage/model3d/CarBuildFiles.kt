package app.otto.garage.model3d

import app.otto.model.CarId
import kotlinx.serialization.Serializable

@Serializable
data class SavedBuild(val id: String, val sent: Set<String> = emptySet(), val started: Boolean = false, val givenUp: Boolean = false)

enum class KeptCar { Kept, Gone, NotFetched, NotSaved }

interface CarBuildFiles {
    suspend fun walk(car: CarId): WalkFiles?

    suspend fun keep(car: CarId, fetch: suspend (into: String) -> FetchAnswer): KeptCar

    suspend fun saved(): Map<CarId, SavedBuild>

    suspend fun save(car: CarId, build: SavedBuild)

    suspend fun forget(car: CarId)

    suspend fun forgetAll()
}

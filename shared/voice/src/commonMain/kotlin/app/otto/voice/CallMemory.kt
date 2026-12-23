package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow

interface CallMemory {
    val recall: Memory

    val shelf: Flow<MemoryShelf>

    fun start()

    suspend fun kept(call: PastCall)

    suspend fun deleted(call: Instant): Boolean

    suspend fun deletedAll(): Boolean

    suspend fun forgetCar(car: CarId): Boolean

    suspend fun learn(text: String, car: CarId?): HandMemory

    suspend fun answer(answer: ProfileAnswer): HandMemory

    suspend fun forget(item: MemoryItem): Forgetting

    suspend fun restore(item: Forgotten): Boolean

    suspend fun forgetEverything(): Boolean

    suspend fun wipe(): Boolean
}

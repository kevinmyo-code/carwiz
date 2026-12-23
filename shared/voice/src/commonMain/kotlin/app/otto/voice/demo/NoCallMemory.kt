package app.otto.voice.demo

import app.otto.model.CarId
import app.otto.voice.CallMemory
import app.otto.voice.Forgetting
import app.otto.voice.Forgotten
import app.otto.voice.HandMemory
import app.otto.voice.Memory
import app.otto.voice.MemoryItem
import app.otto.voice.MemoryShelf
import app.otto.voice.MemoryStore
import app.otto.voice.PastCall
import app.otto.voice.ProfileAnswer
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

object NoCallMemory : CallMemory {
    override val recall: Memory = NothingRemembered

    override val shelf: Flow<MemoryShelf> = flowOf(MemoryShelf.Kept(MemoryStore.Empty))

    override fun start() = Unit

    override suspend fun kept(call: PastCall) = Unit

    override suspend fun deleted(call: Instant): Boolean = true

    override suspend fun deletedAll(): Boolean = true

    override suspend fun forgetCar(car: CarId): Boolean = true

    override suspend fun learn(text: String, car: CarId?): HandMemory = HandMemory.Failed

    override suspend fun answer(answer: ProfileAnswer): HandMemory = HandMemory.Failed

    override suspend fun forget(item: MemoryItem): Forgetting = Forgetting.NothingThere

    override suspend fun restore(item: Forgotten): Boolean = true

    override suspend fun forgetEverything(): Boolean = true

    override suspend fun wipe(): Boolean = true
}

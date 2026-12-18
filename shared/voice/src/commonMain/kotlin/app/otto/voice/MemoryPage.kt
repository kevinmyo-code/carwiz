package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

data class MemoryPage(val profile: List<ProfileTrait>, val aboutYou: List<Remembered>, val cars: List<CarMemories>, val notes: List<CallNote>, val unread: List<UnreadCall>) {
    val empty: Boolean get() = profile.isEmpty() && aboutYou.isEmpty() && cars.isEmpty() && notes.isEmpty() && unread.isEmpty()

    companion object {
        fun of(store: MemoryStore): MemoryPage = MemoryPage(
            profile = store.profile.values.sortedBy { it.answer.slot },
            aboutYou = store.memories.filterIsInstance<Remembered.AboutUser>().sortedByDescending { it.lastMentioned },
            cars = store.memories
                .mapNotNull { memory -> memory.car?.let { it to memory } }
                .groupBy({ it.first }, { it.second })
                .map { (car, kept) -> CarMemories(car, kept.sortedByDescending { it.lastMentioned }) },
            notes = store.notes.sortedByDescending { it.call },
            unread = store.ledger.filterValues { it.unread }.map { (call, state) -> UnreadCall(call, waiting = state is DistillState.Pending) }.sortedByDescending { it.call },
        )
    }
}

data class CarMemories(val car: CarId, val memories: List<Remembered>)

data class UnreadCall(val call: Instant, val waiting: Boolean)

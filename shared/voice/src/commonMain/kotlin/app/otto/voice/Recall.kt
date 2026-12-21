package app.otto.voice

import app.otto.model.CarId
import kotlin.time.Instant

sealed interface Recall {
    data object Off : Recall

    data object Unreadable : Recall

    data class Known(val user: List<Remembered.AboutUser>, val cars: Map<CarId, CarRecall>, val unread: List<Instant>, val profile: List<ProfileAnswer> = emptyList()) : Recall {
        companion object {
            val Nothing = Known(emptyList(), emptyMap(), emptyList())
        }
    }
}

data class CarRecall(val facts: List<Remembered.AboutCar>, val issues: List<Remembered.OpenIssue>, val lastCalls: List<CallNote>, val followUp: String? = null)

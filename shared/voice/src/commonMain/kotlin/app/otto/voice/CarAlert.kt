package app.otto.voice

import app.otto.model.TemperatureUnit
import kotlin.time.Duration

sealed interface CarAlert {
    val kind: AlertKind

    val slot: AlertSlot get() = AlertSlot(kind, bank = null)

    data class HotEngine(val coolant: Int, val limit: Int, val unit: TemperatureUnit, val earlier: Boolean = false) : CarAlert {
        override val kind get() = AlertKind.Heat
    }

    data class NewCodes(val codes: List<NewCarCode>) : CarAlert {
        override val kind get() = AlertKind.Codes
    }

    data class TrimMoved(val bank: Int, val from: Double, val to: Double) : CarAlert {
        override val kind get() = AlertKind.Trim
        override val slot get() = AlertSlot(kind, bank)
    }

    data class TrimBeyond(val bank: Int, val total: Double, val heldFor: Duration) : CarAlert {
        override val kind get() = AlertKind.Trim
        override val slot get() = AlertSlot(kind, bank)
    }

    data class CarSilent(val silentFor: Duration) : CarAlert {
        override val kind get() = AlertKind.Silence
    }
}

data class NewCarCode(val code: CarCode, val pending: Boolean)

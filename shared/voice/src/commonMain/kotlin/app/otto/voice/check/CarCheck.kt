package app.otto.voice.check

import app.otto.model.CarId
import app.otto.model.Vin
import app.otto.voice.GuestCar
import app.otto.voice.GuestReason
import app.otto.voice.SetupStop

sealed interface CarCheck {
    val turn: Int
    val reason: GuestReason
    val entry: VinEntry?
    val step: CheckStep

    data class Asking(
        override val turn: Int = 0,
        override val reason: GuestReason = GuestReason.Buying,
        val reasonSaid: Boolean = false,
        override val entry: VinEntry = VinEntry(),
        override val step: CheckStep = CheckStep.Waiting,
    ) : CarCheck

    data class Known(
        override val turn: Int,
        val guest: GuestCar,
        val model: ModelRecord,
        override val entry: VinEntry? = null,
        override val step: CheckStep = CheckStep.Waiting,
    ) : CarCheck {
        override val reason: GuestReason get() = guest.reason
        val name: String? get() = guest.spoken
        val shortName: String? get() = guest.details.model?.let { model -> listOfNotNull(guest.details.year, model).joinToString(" ") } ?: name
        val headline: CheckHeadline get() = CheckHeadline.of(guest, model)
    }
}

data class VinEntry(val text: String = "", val trouble: VinTrouble? = null)

sealed interface VinTrouble {
    data class NotAVin(val characters: Int) : VinTrouble

    data class OwnCar(val id: CarId, val name: String) : VinTrouble
}

sealed interface CheckStep {
    data object Waiting : CheckStep

    data class LookingUp(val vin: Vin) : CheckStep

    data object Reading : CheckStep

    data class ReadStopped(val why: SetupStop) : CheckStep

    data class LastInOwnCar(val name: String) : CheckStep

    data class ReadOwnCar(val id: CarId, val name: String) : CheckStep
}

val CheckStep.isBusy: Boolean get() = this is CheckStep.LookingUp || this == CheckStep.Reading

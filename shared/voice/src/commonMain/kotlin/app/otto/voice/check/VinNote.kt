package app.otto.voice.check

import app.otto.voice.GuestCar
import app.otto.voice.VinCheck

enum class VinNote { Matches, Differs, NotRead }

val GuestCar.vinNote: VinNote?
    get() = when (vinCheck) {
        VinCheck.Matches -> VinNote.Matches
        VinCheck.Differs -> VinNote.Differs
        VinCheck.CarVinNotRead -> VinNote.NotRead
        VinCheck.NoneGiven -> VinNote.NotRead.takeIf { scan != null && scan.vin == null }
        VinCheck.NotReadYet -> null
    }

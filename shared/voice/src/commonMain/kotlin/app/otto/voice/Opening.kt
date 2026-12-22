package app.otto.voice

import app.otto.model.CarId

sealed interface Opening {
    data class OttoAsks(val question: String) : Opening

    data class UserLeads(val car: String?, val name: String? = null, val followUp: String? = null) : Opening

    data class TellsBuild(val car: CarId, val build: String, val codes: String?, val question: String, val name: String? = null) : Opening
}

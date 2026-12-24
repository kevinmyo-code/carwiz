package app.otto.voice

data class ConsultContext(
    val userSaid: String?,
    val car: CarSnapshot,
    val adapter: AdapterSeen,
    val consultsThisCall: Int,
    val consultedThisTurn: Boolean,
    val ottoSpokeThisTurn: Boolean,
    val offeredLastTurn: ConsultWhy?,
    val hardCase: HardCase? = null,
)

package app.otto.voice

data class ConsultContext(
    val asked: ConsultAsked,
    val userSaid: String?,
    val car: CarSnapshot,
    val adapter: AdapterSeen,
    val consultsThisCall: Int,
    val offeredLastTurn: ConsultWhy?,
)

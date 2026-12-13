package app.otto.voice

data class ConsultContext(val asked: ConsultAsked, val car: CarSnapshot, val adapter: AdapterSeen, val consultsThisCall: Int)

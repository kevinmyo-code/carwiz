package app.otto.voice

data class ModelRequest(
    val car: CarSnapshot,
    val adapter: AdapterSeen,
    val conversation: List<ModelMessage>,
    val live: LiveBlock,
    val toolsAllowed: Boolean = true,
)

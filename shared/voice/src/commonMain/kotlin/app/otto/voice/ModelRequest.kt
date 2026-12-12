package app.otto.voice

data class ModelRequest(val car: CarSnapshot, val conversation: List<ModelMessage>, val toolsAllowed: Boolean = true)

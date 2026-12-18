package app.otto.voice

data class CarCode(val code: String, val meaning: String, val pendingOnly: Boolean = false, val makerSpecific: Boolean = false)

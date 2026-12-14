package app.otto.voice

data class CarCode(val code: String, val meaning: String, val setAt: List<FrameValue> = emptyList())

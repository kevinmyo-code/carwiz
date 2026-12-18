package app.otto.voice

class OttoHangsUp(val goodbye: Goodbye) : Exception("hanging up: ${goodbye.wire}")

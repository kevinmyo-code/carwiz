package app.otto.voice

import app.otto.model.Units

data class LiveSetup(val brief: String, val facts: String, val tools: List<OttoTool>, val units: Units)

package app.otto.graph

class EraseStep(val name: String, val erase: suspend () -> Unit)

class OwnFiles(val steps: List<EraseStep>, val clearDebugLog: suspend () -> Unit)

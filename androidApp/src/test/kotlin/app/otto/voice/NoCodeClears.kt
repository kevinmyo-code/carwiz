package app.otto.voice

import app.otto.garage.ClearGate
import app.otto.garage.ClearRun
import app.otto.garage.ClearsCodes

object NoCodeClears : ClearsCodes {
    override suspend fun check(): ClearGate = error("this test clears no codes")

    override suspend fun clear(): ClearRun = error("this test clears no codes")
}

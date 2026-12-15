package app.otto.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

interface CarTools {
    fun car(): CarSnapshot

    fun adapter(): AdapterSeen

    fun live(): LiveWindow

    val alerts: Flow<RaisedAlert> get() = emptyFlow()

    suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer

    suspend fun quickCheckOffered()

    fun setupDue(trigger: SetupTrigger): Boolean = false

    suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = null
}

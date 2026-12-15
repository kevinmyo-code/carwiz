package app.otto.voice

interface CarTools {
    fun car(): CarSnapshot

    fun adapter(): AdapterSeen

    fun live(): LiveWindow

    fun cardOwner(): CardOwner = CardOwner.of(car())

    fun onCall(): CarOnCall = car().let { CarOnCall(it, CardOwner.of(it)) }

    suspend fun run(call: ModelEvent.ToolCall, issues: KnownIssues): ToolAnswer

    suspend fun quickCheckOffered()

    fun setupDue(trigger: SetupTrigger): Boolean = false

    suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = null
}

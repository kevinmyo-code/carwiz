package app.otto.voice

internal class OwingCarTools(private val retry: SetupRetry, private val base: CarTools = FakeCarTools()) : CarTools by base {
    private var connected: SetupResult.Connected? = null

    override fun setupDue(trigger: SetupTrigger): Boolean = retry.due(trigger)

    override suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = retry.owed(trigger).also { if (it is SetupResult.Connected) connected = it }

    override fun adapter(): AdapterSeen = connected?.let { AdapterSeen.ConnectedNow(it.adapter) } ?: base.adapter()
}

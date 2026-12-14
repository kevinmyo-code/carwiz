package app.otto.voice

internal class OwingCarTools(private val retry: SetupRetry, base: CarTools = FakeCarTools()) : CarTools by base {
    override fun setupDue(trigger: SetupTrigger): Boolean = retry.due(trigger)

    override suspend fun setupOwed(trigger: SetupTrigger): SetupResult? = retry.owed(trigger)
}

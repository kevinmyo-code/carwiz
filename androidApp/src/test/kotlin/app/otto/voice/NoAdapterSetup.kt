package app.otto.voice

object NoAdapterSetup : AdapterSetup {
    override suspend fun connect(): SetupResult = error("this test connects no adapter")
}

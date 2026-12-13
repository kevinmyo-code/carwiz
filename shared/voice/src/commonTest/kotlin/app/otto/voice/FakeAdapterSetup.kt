package app.otto.voice

class FakeAdapterSetup(private vararg val results: SetupResult) : AdapterSetup {
    var asked = 0

    override suspend fun connect(): SetupResult = results[asked++]
}

object NoSetup : AdapterSetup {
    override suspend fun connect(): SetupResult = error("connect_adapter is not set up in this test")
}

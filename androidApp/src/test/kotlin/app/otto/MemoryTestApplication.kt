package app.otto

class MemoryTestApplication : TestOttoApplication() {
    override val reachesBackend: Boolean get() = true
}

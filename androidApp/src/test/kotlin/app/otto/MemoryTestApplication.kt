package app.otto

class MemoryTestApplication : TestOttoApplication() {
    override val reachesGemini: Boolean get() = true
}

package app.otto.voice

class FakeGuestReads(var next: GuestRead) : GuestReads {
    var reads = 0
        private set
    var forgets = 0
        private set

    override suspend fun read(): GuestRead {
        reads++
        return next
    }

    override fun forgetKeptReads() {
        forgets++
    }
}

val noGuestReads = object : GuestReads {
    override suspend fun read(): GuestRead = error("this test reads no guest car")

    override fun forgetKeptReads() = Unit
}

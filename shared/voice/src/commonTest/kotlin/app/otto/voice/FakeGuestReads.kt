package app.otto.voice

class FakeGuestReads(var next: GuestRead) : GuestReads {
    var reads = 0
        private set

    override suspend fun read(): GuestRead {
        reads++
        return next
    }
}

val noGuestReads = GuestReads { error("this test reads no guest car") }

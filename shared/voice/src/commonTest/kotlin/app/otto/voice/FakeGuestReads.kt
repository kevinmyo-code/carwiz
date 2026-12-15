package app.otto.voice

class FakeGuestReads(var next: GuestRead) : GuestReads {
    var reads = 0
        private set
    var after = AdapterAfterGuest.Free
    val checklists = mutableListOf<GuestChecklist>()
    val moves = mutableListOf<String>()

    override suspend fun read(checklist: GuestChecklist): GuestRead {
        reads++
        checklists += checklist
        return next
    }

    override suspend fun movedToGuest() {
        moves += "guest"
    }

    override suspend fun movedToOwnCar(): AdapterAfterGuest {
        moves += "own car"
        return after
    }
}

val noGuestReads = object : GuestReads {
    override suspend fun read(checklist: GuestChecklist): GuestRead = error("this test reads no guest car")

    override suspend fun movedToGuest() = Unit

    override suspend fun movedToOwnCar(): AdapterAfterGuest = AdapterAfterGuest.Free
}

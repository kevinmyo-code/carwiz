package app.otto.sync

enum class SyncState(val sharesWithAccount: Boolean) {
    Off(false),
    Working(true),
    InStep(true),
    Waiting(true),
    AnotherAccount(false),
    Full(true),
    NotSetUp(false),
}

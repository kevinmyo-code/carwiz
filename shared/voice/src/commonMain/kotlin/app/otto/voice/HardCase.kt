package app.otto.voice

enum class HardCase(val said: String) {
    PartDidNotFixIt("a part was already replaced and the trouble is still there"),
    ShopCouldNotFindIt("a shop could not find the cause"),
    ComesAndGoesWithNoCode("the trouble comes and goes, and no code was found"),
    ChecksFineWithNoCode("no code was found, and the checks came back fine"),
}

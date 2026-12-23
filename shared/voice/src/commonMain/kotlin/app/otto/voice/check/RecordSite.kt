package app.otto.voice.check

enum class RecordSite(val url: String) {
    RecallsOnThisCar("https://www.nhtsa.gov/recalls"),
    TheftAndSalvage("https://www.nicb.org/vincheck"),
    TitleHistory("https://www.vinaudit.com/"),
}

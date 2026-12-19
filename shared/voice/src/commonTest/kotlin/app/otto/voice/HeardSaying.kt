package app.otto.voice

fun CallCards.heardSaying(words: String, on: CarOnCall) {
    ottoSaid(words, 0, on)
    heard(words.length)
}

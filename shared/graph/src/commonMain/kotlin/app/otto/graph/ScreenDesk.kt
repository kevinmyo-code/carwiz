package app.otto.graph

import app.otto.voice.ScreenAnswer
import app.otto.voice.ScreenAsk

fun interface ScreenHand {
    fun perform(ask: ScreenAsk): ScreenAnswer
}

class ScreenDesk {
    private var hand: ScreenHand? = null

    fun attach(hand: ScreenHand) {
        this.hand = hand
    }

    fun detach(hand: ScreenHand) {
        if (this.hand === hand) this.hand = null
    }

    fun ask(ask: ScreenAsk): ScreenAnswer = hand?.perform(ask) ?: ScreenAnswer.NotOnScreen
}

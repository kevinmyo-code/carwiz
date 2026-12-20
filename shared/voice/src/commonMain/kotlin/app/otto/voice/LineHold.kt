package app.otto.voice

internal sealed interface LineHold {
    data object Live : LineHold

    data class OnHold(val openingOwed: Boolean) : LineHold
}

package app.otto.background

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class LinkGate {
    private data class Foreground(val app: Boolean = false, val serviceHoldsLink: Boolean = false)

    private val foreground = MutableStateFlow(Foreground())

    val open: Flow<Boolean> = foreground.map { it.app || it.serviceHoldsLink }.distinctUntilChanged()

    val appShown: Flow<Boolean> = foreground.map { it.app }.distinctUntilChanged()

    val appIsShown: Boolean get() = foreground.value.app

    fun appShown(shown: Boolean) = foreground.update { it.copy(app = shown) }

    fun serviceShows(work: BackgroundWork?) = foreground.update { it.copy(serviceHoldsLink = work?.watching != null) }
}

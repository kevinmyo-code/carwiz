package app.otto.voice

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope

fun TestScope.refusalsSeen(route: CallAudioRoute): List<Unit> {
    val seen = mutableListOf<Unit>()
    backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { route.refusals.collect { seen += it } }
    return seen
}

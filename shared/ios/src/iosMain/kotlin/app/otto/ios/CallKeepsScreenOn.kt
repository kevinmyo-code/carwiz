package app.otto.ios

import app.otto.voice.OttoCall
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import platform.UIKit.UIApplication

@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun keepScreenOnDuringCalls(calls: StateFlow<OttoCall?>) {
    calls
        .flatMapLatest { call -> call?.state?.map { !it.over } ?: flowOf(false) }
        .distinctUntilChanged()
        .collect { UIApplication.sharedApplication.idleTimerDisabled = it }
}

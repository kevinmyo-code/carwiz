package app.otto.ios

import app.otto.garage.walk.WalkPhase
import app.otto.voice.OttoCall
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import platform.UIKit.UIApplication

@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun keepScreenOn(calls: StateFlow<OttoCall?>, walk: Flow<WalkPhase>) {
    val calling = calls.flatMapLatest { call -> call?.state?.map { !it.over } ?: flowOf(false) }
    combine(calling, walk.map { it is WalkPhase.CameraOn }) { onCall, walking -> onCall || walking }
        .distinctUntilChanged()
        .collect { UIApplication.sharedApplication.idleTimerDisabled = it }
}

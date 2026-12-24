package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.LifecycleStartEffect
import app.otto.ble.DongleCompanion
import app.otto.garage.ScanState
import app.otto.graph.ScreenDesk
import app.otto.graph.ScreenHand
import app.otto.voice.ScreenAnswer
import app.otto.voice.ScreenAsk

@Composable
internal fun VoiceScreens(desk: ScreenDesk, calls: CallViewModel, garage: GarageViewModel, companion: DongleCompanion, scan: ScanState, covered: Boolean, onGo: (Route) -> Unit) {
    val photos = rememberCallPhotoPicks(calls::photoChosen, calls::photoFailed)
    val adapterScan = rememberScanActions(garage, target = Route.Adapter().scansFor, companion)
    val open = { route: Route ->
        calls.hide()
        onGo(route)
        ScreenAnswer.Done
    }
    val pickPhoto = { pick: (() -> Boolean)? ->
        calls.showLiveCall()
        if (pick?.invoke() == true) ScreenAnswer.Done else ScreenAnswer.NoAppForIt
    }
    val perform by rememberUpdatedState { ask: ScreenAsk ->
        if (covered) {
            ScreenAnswer.Covered
        } else {
            when (ask) {
                is ScreenAsk.Open -> open(ask.page.route())
                ScreenAsk.TakePhoto -> pickPhoto(photos.openCamera)
                ScreenAsk.ChoosePhoto -> pickPhoto(photos.openGallery)
                ScreenAsk.ShowChat -> {
                    calls.showLiveCall()
                    calls.showChat(true)
                    ScreenAnswer.Done
                }
                ScreenAsk.FindAdapter -> {
                    if (scan !is ScanState.Searching) adapterScan.onStart()
                    open(Route.Adapter())
                }
            }
        }
    }
    LifecycleStartEffect(desk) {
        val hand = ScreenHand { perform(it) }
        desk.attach(hand)
        onStopOrDispose { desk.detach(hand) }
    }
}

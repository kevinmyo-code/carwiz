package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.otto.R
import app.otto.voice.FAILURE_SHOWN_FOR
import app.otto.voice.TOAST_SHOWN_FOR

@Composable
fun AppToasts(models: AppModels, modifier: Modifier = Modifier) {
    val garage = models.garage
    val accountNotice by models.account.notice.collectAsStateWithLifecycle()
    val callToast by models.history.toast.collectAsStateWithLifecycle()
    val carAdded by garage.carAdded.collectAsStateWithLifecycle()
    val logbookNotice by garage.logbookNotice.collectAsStateWithLifecycle()
    val photoNotice by garage.photoNotice.collectAsStateWithLifecycle()
    val garageNotSaved by garage.garageNotSaved.collectAsStateWithLifecycle()
    val memoryNotForgotten by garage.memoryNotForgotten.collectAsStateWithLifecycle()
    ToastHost(accountNotice, modifier) { Toast(stringResource(it.toast.text), key = it, shownFor = it.toast.shownFor, onGone = { models.account.noticeGone(it) }) }
    ToastHost(callToast, modifier) { Toast(stringResource(it.notice.text), key = it.id, shownFor = it.notice.shownFor, onGone = { models.history.toastGone(it) }) }
    ToastHost(carAdded, modifier) { Toast(stringResource(R.string.car_added), key = it, shownFor = TOAST_SHOWN_FOR, onGone = { garage.carAddedShown(it) }) }
    ToastHost(logbookNotice, modifier) { Toast(stringResource(it.change.text), key = it, shownFor = TOAST_SHOWN_FOR, onGone = { garage.logbookNoticeGone(it) }) }
    ToastHost(photoNotice, modifier) { Toast(stringResource(it.trouble.text), key = it, shownFor = FAILURE_SHOWN_FOR, onGone = { garage.photoNoticeGone(it) }) }
    ToastHost(garageNotSaved, modifier) { Toast(stringResource(R.string.garage_not_saved), key = it, shownFor = FAILURE_SHOWN_FOR, onGone = { garage.garageNotSavedShown(it) }) }
    ToastHost(memoryNotForgotten, modifier) { Toast(stringResource(R.string.car_notes_not_cleared), key = it, shownFor = FAILURE_SHOWN_FOR, onGone = { garage.memoryNoticeGone(it) }) }
}

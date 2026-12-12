package app.otto.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.otto.R

@Composable
fun NotificationsOffNotice(onOpenAppSettings: () -> Unit, modifier: Modifier = Modifier) {
    Banner(stringResource(R.string.notifications_off), modifier, line = stringResource(R.string.notifications_off_line)) {
        MainButton(stringResource(R.string.app_settings), onOpenAppSettings)
    }
}

@Composable
fun rememberNotificationsOff(): Boolean {
    val context = LocalContext.current
    val notifications = remember(context) { NotificationManagerCompat.from(context) }
    var off by remember { mutableStateOf(!notifications.areNotificationsEnabled()) }
    LifecycleResumeEffect(notifications) {
        off = !notifications.areNotificationsEnabled()
        onPauseOrDispose {}
    }
    return off
}

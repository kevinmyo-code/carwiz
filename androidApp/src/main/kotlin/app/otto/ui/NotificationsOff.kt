package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.otto.R

@Composable
fun NotificationsOffNotice(onOpenAppSettings: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Muted(stringResource(R.string.notifications_off))
        SecondButton(stringResource(R.string.app_settings), onOpenAppSettings)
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

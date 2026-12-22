package app.otto.ui

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import app.otto.R

object OttoIcons {
    val Back: ImageVector @Composable get() = punched(R.drawable.ic_back)
    val ChevronRight: ImageVector @Composable get() = punched(R.drawable.ic_next)
    val ChevronDown: ImageVector @Composable get() = punched(R.drawable.ic_down)
    val Check: ImageVector @Composable get() = punched(R.drawable.ic_check)
    val Close: ImageVector @Composable get() = punched(R.drawable.ic_close)
    val PastCalls: ImageVector @Composable get() = punched(R.drawable.ic_history)
    val Settings: ImageVector @Composable get() = punched(R.drawable.ic_settings)
    val Engine: ImageVector @Composable get() = punched(R.drawable.ic_engine)
    val Dial: ImageVector @Composable get() = punched(R.drawable.ic_otto_dial)
    val HangUp: ImageVector @Composable get() = punched(R.drawable.ic_hang_up)
    val Speaker: ImageVector @Composable get() = punched(R.drawable.ic_speaker)
    val Mute: ImageVector @Composable get() = punched(R.drawable.ic_mute)
    val Car: ImageVector @Composable get() = punched(R.drawable.ic_car)
    val Chat: ImageVector @Composable get() = punched(R.drawable.ic_chat)
    val Camera: ImageVector @Composable get() = punched(R.drawable.ic_photo)
    val Home: ImageVector @Composable get() = punched(R.drawable.ic_app)
    val Send: ImageVector @Composable get() = punched(R.drawable.ic_send)
    val Delete: ImageVector @Composable get() = punched(R.drawable.ic_delete)
    val Gauge: ImageVector @Composable get() = punched(R.drawable.ic_gauge)
    val Link: ImageVector @Composable get() = punched(R.drawable.ic_link)
    val Share: ImageVector @Composable get() = punched(R.drawable.ic_share)
    val Garage: ImageVector @Composable get() = punched(R.drawable.ic_garage)
    val Plus: ImageVector @Composable get() = punched(R.drawable.ic_plus)
    val ThumbsDown: ImageVector @Composable get() = punched(R.drawable.ic_thumbs_down)
    val ThumbsUp: ImageVector @Composable get() = punched(R.drawable.ic_thumbs_up)
}

@Composable
private fun punched(@DrawableRes id: Int): ImageVector = ImageVector.vectorResource(id)

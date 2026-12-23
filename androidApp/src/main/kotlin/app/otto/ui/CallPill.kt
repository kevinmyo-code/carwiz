package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun CallPill(text: String, about: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val onCall = OttoTheme.colors.onCall
    val doors = LocalCallDoors.current
    val door = rememberCallDoor(DoorKind.Pill, OttoTheme.shapes.button)
    Row(
        with(door) { modifier.asDoor() }
            .fillMaxWidth()
            .heightIn(min = OttoSize.callPill)
            .background(OttoTheme.colors.call, OttoTheme.shapes.button)
            .clickable(role = Role.Button, onClick = { doors?.tap(door); onClick() })
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = OttoSize.callPillSides, vertical = OttoSpace.near),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OttoSize.callPillIconGap),
    ) {
        DialMark(onCall, with(door) { Modifier.asDoorDial() }.size(OttoSize.callPillIcon), drawn = { !door.isCarried() })
        Column(Modifier.weight(1f)) {
            Text(text, style = OttoTheme.type.subtitle, color = onCall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            about?.let { Text(it, style = OttoTheme.type.small, color = onCall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
fun CarCallFoot(car: String, callLive: Boolean, onCall: () -> Unit) = CallFoot(stringResource(R.string.home_call_about, car), callLive, onCall)

@Composable
fun CallFoot(about: String?, callLive: Boolean, onCall: () -> Unit) {
    Foot {
        if (callLive) {
            CallPill(stringResource(R.string.home_return), about = null, onCall)
        } else {
            CallPill(stringResource(R.string.call_otto), about, onCall)
        }
    }
}

@Composable
fun Foot(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSize.callPillBelow),
        content = content,
    )
}

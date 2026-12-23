package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun CallBar(look: CallLook, callTime: () -> String?, onReturn: () -> Unit, modifier: Modifier = Modifier) {
    val onCall = OttoTheme.colors.onCall
    val doors = LocalCallDoors.current
    val door = rememberCallDoor(DoorKind.Bar, OttoTheme.shapes.button)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = OttoSpace.row, vertical = OttoSpace.tight)
            .then(with(door) { Modifier.asDoor() })
            .heightIn(min = OttoSize.callBar)
            .background(OttoTheme.colors.call, OttoTheme.shapes.button)
            .clickable(role = Role.Button, onClick = { doors?.tap(door); onReturn() })
            .padding(horizontal = OttoSize.callBarSides),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(OttoSpace.row),
    ) {
        Lamp(onCall)
        if (pairsFit()) {
            WayBack(Modifier.weight(1f))
            StateAndTime(look, callTime)
        } else {
            Column(Modifier.weight(1f)) {
                WayBack()
                StateAndTime(look, callTime)
            }
        }
    }
}

@Composable
private fun WayBack(modifier: Modifier = Modifier) = Text(stringResource(R.string.call_bar), modifier, style = OttoTheme.type.strong, color = OttoTheme.colors.onCall)

@Composable
private fun StateAndTime(look: CallLook, callTime: () -> String?) =
    Text(listOfNotNull(stringResource(look.word), callTime()).joinToString(" "), style = OttoTheme.type.small, color = OttoTheme.colors.onCall)

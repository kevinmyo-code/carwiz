package app.otto.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.voice.TypedMessage

@Composable
fun MessageField(onSend: (String) -> Unit, modifier: Modifier = Modifier) {
    var message by rememberSaveable { mutableStateOf("") }
    val ready = message.isNotBlank()
    val send = {
        onSend(message.trim())
        message = ""
    }
    val sendLabel = stringResource(R.string.send)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        Field(
            value = message,
            onValueChange = { message = TypedMessage.capped(it) },
            modifier = Modifier.weight(1f),
            placeholder = stringResource(R.string.call_message),
            singleLine = false,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (ready) send() }),
            look = FieldLook.OnCallPage,
        )
        KeyDisc(
            OttoIcons.Send,
            on = true,
            OttoSize.sendKey,
            OttoSize.icon,
            modifier = Modifier
                .clickable(enabled = ready, role = Role.Button, onClick = send)
                .semantics { contentDescription = sendLabel }
                .alpha(if (ready) 1f else OFF_KEY_ALPHA),
        )
    }
}

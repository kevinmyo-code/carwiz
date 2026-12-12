package app.otto.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun MessageField(onSend: (String) -> Unit, modifier: Modifier = Modifier) {
    var message by rememberSaveable { mutableStateOf("") }
    val ready = message.isNotBlank()
    val send = {
        onSend(message.trim())
        message = ""
    }
    val colors = OttoTheme.colors
    val sendLabel = stringResource(R.string.send)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            modifier = Modifier.weight(1f).heightIn(min = OttoSize.field),
            textStyle = OttoTheme.type.lead.copy(lineHeight = 24.sp),
            placeholder = { Text(stringResource(R.string.call_message), style = OttoTheme.type.lead.copy(lineHeight = 24.sp)) },
            shape = OttoTheme.shapes.field,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.ink,
                unfocusedTextColor = colors.ink,
                focusedBorderColor = colors.ink,
                unfocusedBorderColor = colors.line,
                focusedPlaceholderColor = colors.muted,
                unfocusedPlaceholderColor = colors.muted,
                cursorColor = colors.ink,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { if (ready) send() }),
        )
        KeyDisc(
            OttoIcons.Send,
            KeyLook.Plain,
            OttoSize.sendKey,
            OttoSize.icon,
            modifier = Modifier
                .clickable(enabled = ready, role = Role.Button, onClick = send)
                .semantics { contentDescription = sendLabel },
            enabled = ready,
        )
    }
}

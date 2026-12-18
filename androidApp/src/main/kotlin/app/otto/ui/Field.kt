package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    isError: Boolean = false,
    help: String? = null,
    unit: String? = null,
    textStyle: TextStyle = OttoTheme.type.lead,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = OttoTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        label?.let { Text(it, Modifier.clearAndSetSemantics {}, style = OttoTheme.type.label, color = colors.muted) }
        val interaction = remember { MutableInteractionSource() }
        val look = fieldColors()
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = OttoSize.field)
                .semantics { label?.let { text = AnnotatedString(it) } },
            textStyle = textStyle.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.ink),
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            interactionSource = interaction,
        ) { inner ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = inner,
                enabled = true,
                singleLine = singleLine,
                visualTransformation = VisualTransformation.None,
                interactionSource = interaction,
                isError = isError,
                placeholder = placeholder?.let { { Text(it, style = textStyle) } },
                suffix = unit?.let { { Text(it, Modifier.padding(start = OttoSpace.near), style = OttoTheme.type.heading, color = colors.muted) } },
                colors = look,
                contentPadding = OutlinedTextFieldDefaults.contentPadding(start = OttoSpace.gutter, end = OttoSpace.gutter),
                container = {
                    OutlinedTextFieldDefaults.Container(
                        enabled = true,
                        isError = isError,
                        interactionSource = interaction,
                        colors = look,
                        shape = OttoTheme.shapes.field,
                        focusedBorderThickness = OttoStroke.ring,
                        unfocusedBorderThickness = OttoStroke.control,
                    )
                },
            )
        }
        help?.let { Muted(it) }
    }
}

@Composable
private fun fieldColors(): TextFieldColors {
    val colors = OttoTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.ink,
        unfocusedTextColor = colors.ink,
        errorTextColor = colors.ink,
        focusedContainerColor = colors.sunk,
        unfocusedContainerColor = colors.sunk,
        errorContainerColor = colors.sunk,
        focusedBorderColor = colors.ink,
        unfocusedBorderColor = colors.line,
        errorBorderColor = colors.ink,
        focusedPlaceholderColor = colors.muted,
        unfocusedPlaceholderColor = colors.muted,
        cursorColor = colors.ink,
        errorCursorColor = colors.ink,
    )
}

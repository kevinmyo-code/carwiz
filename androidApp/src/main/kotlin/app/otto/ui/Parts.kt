package app.otto.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import app.otto.theme.OttoColors
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

@Composable
fun Section(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.ruleStrong)
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = OttoSpace.row),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
            content = content,
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text.uppercase(), style = OttoTheme.type.label, color = OttoTheme.colors.muted)
}

@Composable
fun Note(text: String, line: String? = null) {
    Column(Modifier.padding(horizontal = OttoSpace.gutter, vertical = OttoSpace.row), verticalArrangement = Arrangement.spacedBy(OttoSpace.tight)) {
        Text(text, style = OttoTheme.type.body, color = OttoTheme.colors.ink)
        line?.let { Muted(it) }
    }
}

@Composable
fun Lamp(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(OttoSize.lamp).background(color))
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
}

enum class TagTone { Neutral, Fault, Overdue }

@Composable
fun Tag(text: String, tone: TagTone, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    val (fill, ink, edge) = when (tone) {
        TagTone.Neutral -> Triple(Color.Transparent, colors.ink, colors.line)
        TagTone.Fault -> Triple(Color.Transparent, colors.fault, colors.fault)
        TagTone.Overdue -> Triple(colors.warning, colors.onWarning, colors.warningEdge)
    }
    Text(
        text.uppercase(),
        modifier = modifier
            .heightIn(min = OttoSize.tag)
            .background(fill, OttoTheme.shapes.tag)
            .border(OttoStroke.control, edge, OttoTheme.shapes.tag)
            .padding(horizontal = OttoSize.tagPadding)
            .wrapContentHeight(),
        style = OttoTheme.type.label,
        color = ink,
    )
}

private val buttonPadding = PaddingValues(horizontal = OttoSize.buttonPadding)

@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = OttoTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = OttoSize.button),
        shape = OttoTheme.shapes.button,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.ink,
            contentColor = colors.onInk,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = colors.line,
        ),
        border = if (enabled) null else disabledEdge(colors),
        contentPadding = buttonPadding,
    ) {
        Text(text, style = OttoTheme.type.button)
    }
}

@Composable
fun CallButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = OttoTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = OttoSize.wideCall),
        shape = OttoTheme.shapes.button,
        colors = ButtonDefaults.buttonColors(containerColor = colors.call, contentColor = colors.onCall),
        contentPadding = buttonPadding,
    ) {
        Text(text, style = OttoTheme.type.button, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun FootBar(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.ruleStrong)
        Column(
            Modifier.fillMaxWidth().padding(start = OttoSpace.gutter, end = OttoSpace.gutter, top = OttoSpace.row, bottom = OttoSpace.gutter),
            content = content,
        )
    }
}

@Composable
fun SecondButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = OttoTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = OttoSize.button),
        shape = OttoTheme.shapes.button,
        border = if (enabled) BorderStroke(OttoStroke.control, colors.line) else disabledEdge(colors),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.ink, disabledContentColor = colors.line),
        contentPadding = buttonPadding,
    ) {
        Text(text, style = OttoTheme.type.button)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = OttoSize.touch),
        enabled = enabled,
        shape = OttoTheme.shapes.button,
        colors = ButtonDefaults.textButtonColors(contentColor = OttoTheme.colors.ink, disabledContentColor = OttoTheme.colors.line),
    ) {
        Text(text, style = OttoTheme.type.strong, textDecoration = TextDecoration.Underline)
    }
}

private fun disabledEdge(colors: OttoColors) = BorderStroke(OttoStroke.control, colors.quiet)

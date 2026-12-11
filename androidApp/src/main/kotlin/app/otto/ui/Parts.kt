package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoTheme

@Composable
fun Section(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(OttoTheme.colors.card, OttoTheme.shapes.card)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = OttoTheme.type.small, color = OttoTheme.colors.muted)
}

@Composable
fun Tag(text: String, background: Color, foreground: Color) {
    Text(
        text,
        modifier = Modifier
            .background(background, OttoTheme.shapes.tag)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        style = OttoTheme.type.label,
        color = foreground,
    )
}

@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = OttoTheme.shapes.pill,
        colors = ButtonDefaults.buttonColors(containerColor = OttoTheme.colors.ink, contentColor = OttoTheme.colors.onInk),
    ) {
        Text(text, style = OttoTheme.type.strong)
    }
}

@Composable
fun SecondButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), shape = OttoTheme.shapes.pill) {
        Text(text, style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), enabled = enabled) {
        Text(text, style = OttoTheme.type.strong, color = if (enabled) OttoTheme.colors.ink else OttoTheme.colors.muted)
    }
}

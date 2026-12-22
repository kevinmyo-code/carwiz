package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun PreviewPaper(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = OttoTheme.colors
    Column(modifier.fillMaxWidth().background(colors.sunk, OttoTheme.shapes.field).padding(OttoSpace.row)) {
        Column(
            Modifier.fillMaxWidth().background(colors.paper, OttoTheme.shapes.thumbnail).padding(OttoSpace.gutter),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.near),
            content = content,
        )
    }
}

@Composable
fun PaperLine(text: String) {
    Text(text, style = OttoTheme.type.small, color = OttoTheme.colors.paperMuted)
}

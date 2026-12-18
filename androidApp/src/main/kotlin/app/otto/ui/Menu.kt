package app.otto.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.otto.theme.OttoSize
import app.otto.theme.OttoStroke
import app.otto.theme.OttoTheme

private const val OFF_ALPHA = 0.5f

@Composable
fun Menu(expanded: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(min = OttoSize.menuWidth),
        shape = OttoTheme.shapes.field,
        containerColor = OttoTheme.colors.ink,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        content = content,
    )
}

@Composable
fun MenuRow(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, mark: ImageVector? = null) {
    val onInk = OttoTheme.colors.onInk
    val off = onInk.copy(alpha = OFF_ALPHA)
    DropdownMenuItem(
        text = { Text(text, style = OttoTheme.type.heading) },
        onClick = onClick,
        enabled = enabled,
        trailingIcon = mark?.let { { Icon(it, contentDescription = null) } },
        colors = MenuDefaults.itemColors(
            textColor = onInk,
            trailingIconColor = onInk,
            disabledTextColor = off,
            disabledTrailingIconColor = off,
        ),
        contentPadding = PaddingValues(horizontal = OttoSize.menuSides),
        modifier = modifier.heightIn(min = OttoSize.menuRow),
    )
}

@Composable
fun MenuRule() {
    HorizontalDivider(thickness = OttoStroke.rule, color = OttoTheme.colors.onInk.copy(alpha = OFF_ALPHA / 2))
}

package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

private val numberDisc @Composable get() = with(LocalDensity.current) { 22.sp.toDp() }.coerceAtLeast(22.dp)

val numberedTextInset @Composable get() = numberDisc + OttoSpace.near

@Composable
fun NumberedRow(number: Int?, title: String, detail: String?, modifier: Modifier = Modifier) {
    Row(modifier.padding(vertical = OttoSpace.near), horizontalArrangement = Arrangement.spacedBy(OttoSpace.near), verticalAlignment = Alignment.Top) {
        number?.let { NumberDisc(it) }
        Column(Modifier.weight(1f)) {
            Text(title, style = OttoTheme.type.strong, color = OttoTheme.colors.ink)
            detail?.let { Muted(it) }
        }
    }
}

@Composable
private fun NumberDisc(number: Int) {
    Box(Modifier.size(numberDisc).background(OttoTheme.colors.ink, CircleShape), contentAlignment = Alignment.Center) {
        Text(number.toString(), style = OttoTheme.type.code.copy(fontSize = 13.sp, lineHeight = 16.sp), color = OttoTheme.colors.card)
    }
}

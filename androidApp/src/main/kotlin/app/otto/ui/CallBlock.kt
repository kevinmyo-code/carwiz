package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import app.otto.theme.OttoSize
import app.otto.theme.OttoTheme

@Composable
fun CallBlock(text: String, about: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val onCall = OttoTheme.colors.onCall
    Box(
        modifier
            .clip(OttoTheme.shapes.card)
            .background(OttoTheme.colors.call)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {},
    ) {
        Icon(
            OttoIcons.Dial,
            contentDescription = null,
            tint = onCall,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = OttoSize.dialPastRight, y = -OttoSize.dialPastTop)
                .requiredSize(OttoSize.dialMark),
        )
        Column(Modifier.fillMaxSize().padding(OttoSize.callBlockPadding), verticalArrangement = Arrangement.Bottom) {
            Text(text, style = OttoTheme.type.hero, color = onCall)
            about?.let { Text(it, style = OttoTheme.type.body, color = onCall) }
        }
    }
}

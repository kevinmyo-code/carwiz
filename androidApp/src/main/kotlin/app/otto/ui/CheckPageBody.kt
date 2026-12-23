package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import app.otto.theme.OttoSpace

private const val WAITING_DIMMEST = 0.5f

@Composable
fun CheckPageBody(title: String, line: String?, onBack: () -> Unit, modifier: Modifier = Modifier, foot: (@Composable () -> Unit)? = null, blocks: LazyListScope.() -> Unit) {
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(title, line = line)
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
            content = blocks,
        )
        foot?.invoke()
    }
}

@Composable
fun WaitingBlock(text: String) {
    val breath = rememberBreath(WAITING_DIMMEST)
    Block { Muted(text, Modifier.graphicsLayer { alpha = breath() }) }
}

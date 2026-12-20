package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.garage.guide.RepairGuide
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun RepairGuidesScreen(carName: String, guides: List<RepairGuide>, onOpen: (RepairGuide) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.repair_guides), line = carName)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.near, bottom = OttoSpace.section),
            verticalArrangement = Arrangement.spacedBy(OttoSpace.apart),
        ) {
            Text(
                stringResource(if (guides.isEmpty()) R.string.repair_guides_none else R.string.repair_guides_ask_otto),
                Modifier.padding(horizontal = OttoSpace.section - OttoSpace.row),
                style = OttoTheme.type.body,
                color = OttoTheme.colors.muted,
            )
            if (guides.isNotEmpty()) {
                ListBlock {
                    Ruled(guides) { guide -> OpenRow(guide.title, guideEffort(guide), { onOpen(guide) }) }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun RepairGuidesPreview() {
    OttoTheme {
        RepairGuidesScreen(
            carName = "Daily driver",
            guides = listOf(previewGuide),
            onOpen = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}

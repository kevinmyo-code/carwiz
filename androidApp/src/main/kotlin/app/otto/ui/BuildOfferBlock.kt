package app.otto.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.model.Build
import app.otto.model.BuildFacts
import app.otto.model.Plant
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme

@Composable
fun BuildOfferBlock(facts: BuildFacts, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Block(modifier, padding = PaddingValues(start = OttoSpace.block, top = OttoSpace.near, end = OttoSpace.near, bottom = OttoSpace.block)) {
        Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
            Column(Modifier.weight(1f).padding(top = OttoSpace.near), verticalArrangement = Arrangement.spacedBy(OttoSpace.lines)) {
                Text(
                    facts.car?.let { stringResource(R.string.build_offer, it) } ?: stringResource(R.string.build_offer_unnamed),
                    style = OttoTheme.type.heading,
                    color = OttoTheme.colors.ink,
                )
                offerLine(facts.build)?.let { Text(it, style = OttoTheme.type.body, color = OttoTheme.colors.muted) }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(OttoSize.touch)) {
                Icon(OttoIcons.Close, contentDescription = stringResource(R.string.close), tint = OttoTheme.colors.ink)
            }
        }
    }
}

@Composable
private fun offerLine(build: Build): String? = build.plant?.let { stringResource(R.string.build_offer_plant, it.place) } ?: build.horsepower?.let { stringResource(R.string.build_offer_power, it) }

@PreviewLightDark
@Composable
private fun BuildOfferPreview() {
    OttoTheme { BuildOfferBlock(BuildFacts("F-150", engine = null, Build(plant = Plant("Dearborn", "Michigan", "United States"))), onClose = {}) }
}

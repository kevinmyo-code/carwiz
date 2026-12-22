package app.otto.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.theme.OttoSize
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.BadCallWhy
import app.otto.voice.CallRating
import app.otto.voice.RateQuestion

private val whyWords = listOf(
    BadCallWhy.Misheard to R.string.rate_call_misheard,
    BadCallWhy.WrongDiagnosis to R.string.rate_call_wrong_diagnosis,
    BadCallWhy.TooSlow to R.string.rate_call_too_slow,
    BadCallWhy.SomethingElse to R.string.rate_call_something_else,
)

@Composable
fun CallRatingBlock(question: RateQuestion, onRate: (CallRating) -> Unit, modifier: Modifier = Modifier) {
    Block(modifier, padding = PaddingValues(start = OttoSpace.block, top = OttoSpace.near, end = OttoSpace.near, bottom = OttoSpace.near), spacing = OttoSpace.lines) {
        when (question) {
            RateQuestion.HowItWent -> QuestionRow(R.string.rate_call, onClose = { onRate(CallRating.Skipped) }) {
                ThumbKey(OttoIcons.ThumbsUp, R.string.rate_call_good) { onRate(CallRating.Good) }
                ThumbKey(OttoIcons.ThumbsDown, R.string.rate_call_bad) { onRate(CallRating.Bad(BadCallWhy.NotAsked)) }
            }
            RateQuestion.WhatWentWrong -> {
                QuestionRow(R.string.rate_call_why, onClose = { onRate(CallRating.Bad(BadCallWhy.NotSaid)) })
                WhyChips { onRate(CallRating.Bad(it)) }
            }
        }
    }
}

@Composable
private fun QuestionRow(@StringRes question: Int, onClose: () -> Unit, keys: @Composable RowScope.() -> Unit = {}) {
    Row(horizontalArrangement = Arrangement.spacedBy(OttoSpace.near), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(question), Modifier.weight(1f), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
        keys()
        IconButton(onClick = onClose, modifier = Modifier.size(OttoSize.touch)) {
            Icon(OttoIcons.Close, contentDescription = stringResource(R.string.close), tint = OttoTheme.colors.ink)
        }
    }
}

@Composable
private fun ThumbKey(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(OttoSize.touch).background(OttoTheme.colors.sunk, OttoTheme.shapes.key)) {
        Icon(icon, contentDescription = stringResource(label), tint = OttoTheme.colors.ink)
    }
}

@Composable
private fun WhyChips(onPick: (BadCallWhy) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(OttoSpace.near)) {
        whyWords.forEach { (why, word) ->
            Box(Modifier.heightIn(min = OttoSize.touch).clickable(role = Role.Button) { onPick(why) }, contentAlignment = Alignment.Center) {
                Chip(stringResource(word), ChipTone.Neutral)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun CallRatingPreview() {
    OttoTheme { CallRatingBlock(RateQuestion.HowItWent, onRate = {}) }
}

@PreviewLightDark
@Composable
private fun CallRatingWhyPreview() {
    OttoTheme { CallRatingBlock(RateQuestion.WhatWentWrong, onRate = {}) }
}

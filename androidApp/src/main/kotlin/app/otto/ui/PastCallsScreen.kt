package app.otto.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.otto.R
import app.otto.theme.OttoSpace
import app.otto.theme.OttoTheme
import app.otto.voice.PastCall
import app.otto.voice.PastCalls
import app.otto.voice.PastLine
import app.otto.voice.TranscriptLine.Who
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@Composable
fun PastCallsScreen(calls: PastCalls, synced: Boolean, onOpen: (PastCall) -> Unit, onDeleteAll: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var asking by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        TopBar(onBack)
        ScreenTitle(stringResource(R.string.past_calls))
        LoadRoom(calls is PastCalls.Loading, Modifier.fillMaxWidth().weight(1f), placeholder = Modifier.padding(horizontal = OttoSpace.row, vertical = OttoSpace.apart)) {
            PastCallsList(calls, onOpen, onAskDeleteAll = { asking = true })
        }
    }
    if (asking) {
        DeleteSheet(
            title = stringResource(R.string.delete_all_calls_title),
            body = stringResource(R.string.delete_all_calls_body),
            onDelete = {
                asking = false
                onDeleteAll()
            },
            onDismiss = { asking = false },
            secondBody = stringResource(R.string.delete_all_calls_on_all_phones).takeIf { synced },
        )
    }
}

@Composable
private fun PastCallsList(calls: PastCalls, onOpen: (PastCall) -> Unit, onAskDeleteAll: () -> Unit) {
    Column {
        when (calls) {
            PastCalls.Loading -> Unit
            PastCalls.Unreadable -> {
                Note(stringResource(R.string.past_calls_unreadable))
                DeleteAllButton(Modifier.padding(horizontal = OttoSpace.row), onAskDeleteAll)
            }
            is PastCalls.Kept -> if (calls.calls.isEmpty()) {
                Note(stringResource(R.string.past_calls_none), stringResource(R.string.past_calls_none_line))
            } else {
                LazyColumn(
                    Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(start = OttoSpace.row, end = OttoSpace.row, top = OttoSpace.apart, bottom = OttoSpace.section),
                ) {
                    item {
                        ListBlock { Ruled(calls.calls) { call -> PastCallRow(call, onOpen = { onOpen(call) }) } }
                    }
                    item { DeleteAllButton(Modifier.padding(top = OttoSpace.apart), onAskDeleteAll) }
                }
            }
        }
    }
}

@Composable
private fun PastCallRow(call: PastCall, onOpen: () -> Unit) {
    val openLabel = stringResource(R.string.open_past_call, pastCallLine(call))
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = openLabel }
            .padding(vertical = OttoSpace.row),
        verticalArrangement = Arrangement.spacedBy(OttoSpace.tight),
    ) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(callStart(call.started), Modifier.padding(end = OttoSpace.near).alignByBaseline(), style = OttoTheme.type.heading, color = OttoTheme.colors.ink)
            Muted(listOfNotNull(call.car, callLength(call.length)).joinToString(PARTS_APART), Modifier.alignByBaseline())
        }
        call.gist?.let { Text(it, style = OttoTheme.type.body, color = OttoTheme.colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
private fun DeleteAllButton(modifier: Modifier, onClick: () -> Unit) {
    SecondButton(stringResource(R.string.delete_all_calls), onClick, modifier)
}

@PreviewLightDark
@Composable
private fun PastCallsPreview() {
    OttoTheme {
        PastCallsScreen(
            PastCalls.Kept(
                listOf(
                    PastCall(
                        Instant.parse("2026-12-12T09:00:00Z"),
                        "Daily driver",
                        84.seconds,
                        listOf(PastLine.Said(Who.Otto, "Otto here.", 0.seconds), PastLine.Said(Who.User, "The engine light came on.", 3.seconds)),
                    ),
                ),
            ),
            synced = false,
            onOpen = {},
            onDeleteAll = {},
            onBack = {},
            modifier = Modifier.fillMaxSize().background(OttoTheme.colors.page),
        )
    }
}

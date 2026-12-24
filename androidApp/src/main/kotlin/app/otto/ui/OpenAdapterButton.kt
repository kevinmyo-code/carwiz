package app.otto.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.otto.R

@Composable
fun OpenAdapterButton(onOpen: () -> Unit, modifier: Modifier = Modifier) = SecondButton(stringResource(R.string.adapter_title), onOpen, modifier.fillMaxWidth())

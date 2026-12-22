package app.otto.ui

import kotlinx.coroutines.flow.MutableStateFlow

val noGiving = GiveActions(MutableStateFlow(null), onLook = {}, onMake = {}, onSend = {}, onCancel = {}, onDelete = {})

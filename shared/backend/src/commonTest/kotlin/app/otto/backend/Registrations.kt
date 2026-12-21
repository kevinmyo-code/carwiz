package app.otto.backend

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

fun registrations(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

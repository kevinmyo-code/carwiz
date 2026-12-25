package app.otto.garage

import app.otto.model.CarId
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope

@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.carWatch(
    radio: AdapterRadio,
    saved: SavedGarage,
    callUp: Flow<Boolean> = MutableStateFlow(false),
    appShown: Flow<Boolean> = MutableStateFlow(false),
    holdFile: MemoryFile = MemoryFile(),
    driveFiles: DriveFiles = MemoryDriveFiles(),
    scope: CoroutineScope = backgroundScope,
    decoder: VinDecoder = vinNeverDecodes,
) = CarWatch(
    scope,
    radio,
    saved,
    SavedHold(holdFile),
    foreground = MutableStateFlow(true),
    appShown = appShown,
    callUp = callUp,
    now = { Instant.fromEpochMilliseconds(testScheduler.currentTime) },
    time = testScheduler.timeSource,
    newId = { CarId("new") },
    decoder = decoder,
    drives = DriveBook(driveFiles),
)

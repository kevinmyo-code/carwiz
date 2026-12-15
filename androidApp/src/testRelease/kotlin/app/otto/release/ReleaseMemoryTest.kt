package app.otto.release

import app.otto.MemorySwitchChecks
import app.otto.MemoryTestApplication
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = MemoryTestApplication::class)
class ReleaseMemoryTest : MemorySwitchChecks()

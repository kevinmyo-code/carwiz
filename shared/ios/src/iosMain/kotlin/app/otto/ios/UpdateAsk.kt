package app.otto.ios

import app.otto.graph.UpdateNeed
import app.otto.graph.UpdatePrompt

class UpdateAsk(val mustUpdate: Boolean, val storeUrl: String)

internal fun updateAsk(prompt: UpdatePrompt): UpdateAsk? = prompt.storeUrl?.let { UpdateAsk(prompt.need == UpdateNeed.Required, it) }

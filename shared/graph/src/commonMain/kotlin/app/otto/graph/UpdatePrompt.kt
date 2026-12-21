package app.otto.graph

import app.otto.backend.WantedBuilds

enum class UpdateNeed { Recommended, Required }

data class UpdatePrompt(val need: UpdateNeed, val wantedBuild: Int, val storeUrl: String?)

internal fun WantedBuilds.promptFor(build: Int, declined: Int?): UpdatePrompt? {
    minimum?.takeIf { build < it }?.let { return UpdatePrompt(UpdateNeed.Required, it, storeUrl) }
    return recommended?.takeIf { build < it && (declined == null || declined < it) }?.let { UpdatePrompt(UpdateNeed.Recommended, it, storeUrl) }
}

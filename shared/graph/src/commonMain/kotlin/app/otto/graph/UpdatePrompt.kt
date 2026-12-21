package app.otto.graph

import app.otto.backend.WantedBuilds

enum class UpdateNeed { Recommended, Required }

data class UpdatePrompt(val need: UpdateNeed, val wantedBuild: Int, val storeUrl: String?) {
    internal fun isDeclined(declinedBuild: Int?): Boolean = need == UpdateNeed.Recommended && declinedBuild != null && wantedBuild <= declinedBuild
}

internal fun WantedBuilds.promptFor(build: Int): UpdatePrompt? =
    minimum?.takeIf { build < it }?.let { UpdatePrompt(UpdateNeed.Required, it, storeUrl) }
        ?: recommended?.takeIf { build < it }?.let { UpdatePrompt(UpdateNeed.Recommended, it, storeUrl) }

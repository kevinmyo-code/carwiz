package app.otto.backend

import app.otto.garage.model3d.BuildAnswer
import app.otto.garage.model3d.BuildRefusal
import app.otto.garage.model3d.CarBuildServer

object NoCarBuilds : CarBuildServer {
    private val none = BuildAnswer.Refused(BuildRefusal.NotSetUp)

    override suspend fun ask(build: String, photos: Int) = none

    override suspend fun state(build: String) = none

    override suspend fun giveUp(build: String) = true
}

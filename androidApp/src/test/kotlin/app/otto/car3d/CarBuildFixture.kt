package app.otto.car3d

import app.otto.garage.model3d.BuildAnswer
import app.otto.garage.model3d.BuildFile
import app.otto.garage.model3d.BuildPass
import app.otto.garage.model3d.BuildState
import app.otto.garage.model3d.CarBuildDesk
import app.otto.garage.model3d.CarBuildFiles
import app.otto.garage.model3d.CarBuildServer
import app.otto.garage.model3d.CarBuilds
import app.otto.garage.model3d.FetchAnswer
import app.otto.garage.model3d.SendAnswer
import app.otto.garage.model3d.StartAnswer
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

class FakeCarBuilder(private val car: ByteArray = carZip()) : CarBuildServer, CarBuildDesk {
    val arrived = mutableListOf<String>()
    var state: BuildState = BuildState.Working

    override suspend fun ask(build: String, photos: Int) = BuildAnswer.Done(BuildPass(build, "pass"))

    override suspend fun state(build: String) = BuildAnswer.Done(state)

    override suspend fun giveUp(build: String) = true

    override suspend fun send(to: BuildPass, file: BuildFile): SendAnswer {
        check(File(file.path).exists()) { "${file.name} is not on the phone" }
        arrived += file.name
        return SendAnswer.Kept
    }

    override suspend fun start(build: BuildPass) = StartAnswer.Started

    override suspend fun fetch(from: BuildPass, into: String): FetchAnswer {
        File(into).writeBytes(car)
        return FetchAnswer.Fetched
    }

    override suspend fun delete(car: BuildPass) = Unit
}

fun carBuilds(files: CarBuildFiles, builder: FakeCarBuilder = FakeCarBuilder(), scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined)) = CarBuilds(builder, builder, files, scope)

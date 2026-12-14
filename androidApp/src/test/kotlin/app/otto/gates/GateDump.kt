package app.otto.gates

import java.io.File
import kotlin.test.Test

class GateDump {
    @Test
    fun writesTheRequestBodyOfEveryCase() {
        val folder = File(requireNotNull(System.getProperty(FOLDER_PROPERTY)) { "run it with ./gradlew :androidApp:dumpGates" })
        folder.mkdirs()
        folder.listFiles { file -> file.extension == "json" }.orEmpty().forEach { it.delete() }
        GateCases.all().forEach { case -> File(folder, "${case.name}.json").writeText(GateFile.of(case).toString()) }
    }

    companion object {
        const val FOLDER_PROPERTY = "otto.gates.out"
    }
}

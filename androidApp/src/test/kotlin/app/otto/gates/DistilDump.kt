package app.otto.gates

import app.otto.bedrock.ConverseRequest
import app.otto.bedrock.DistilRequest
import java.io.File
import kotlin.test.Test
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class DistilDump {
    @Test
    fun writesTheRequestBodyOfEveryDistilCase() {
        val folder = File(requireNotNull(System.getProperty(FOLDER_PROPERTY)) { "run it with ./gradlew :androidApp:dumpDistils" })
        folder.mkdirs()
        folder.listFiles { file -> file.extension == "json" }.orEmpty().forEach { it.delete() }
        DistilCases.all().forEach { case ->
            val dumped = buildJsonObject {
                put("case", case.name)
                put("model", ConverseRequest.MODEL)
                put("body", DistilRequest.body(case.call, emptyList(), case.profile, case.diagnoses))
            }
            File(folder, "${case.name}.json").writeText(dumped.toString())
        }
    }

    companion object {
        const val FOLDER_PROPERTY = "otto.distils.out"
    }
}

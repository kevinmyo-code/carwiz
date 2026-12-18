package app.otto.gates

import app.otto.gemini.GeminiDistilRequest
import app.otto.gemini.GeminiRoute
import app.otto.gemini.GeminiTextRequest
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
                put("url", GeminiRoute.Direct(key = "").streamUrl(GeminiTextRequest.MODEL))
                put("body", GeminiDistilRequest.body(case.call, emptyList(), case.profile))
            }
            File(folder, "${case.name}.json").writeText(dumped.toString())
        }
    }

    companion object {
        const val FOLDER_PROPERTY = "otto.distils.out"
    }
}

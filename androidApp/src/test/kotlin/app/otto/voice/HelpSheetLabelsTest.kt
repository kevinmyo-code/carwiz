package app.otto.voice

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HelpSheetLabelsTest {
    private val android = File(checkNotNull(System.getProperty("otto.screens.android")))
    private val iphone = File(checkNotNull(System.getProperty("otto.screens.iphone")))

    private fun labels(phone: PhoneKind): Set<String> =
        AppTrouble.entries.flatMap { HelpSheet.lines(it, phone) }.flatMap { line -> QUOTED.findAll(line).map { it.groupValues[1] } }.toSet()

    private fun File.text(extension: String, except: String? = null): String =
        walkTopDown().filter { it.extension == extension && it.name != except }.sorted().joinToString("\n") { it.readText() }

    private fun missing(labels: Set<String>, keysOf: Map<String, List<String>>, shown: (key: String) -> Boolean): List<String> =
        labels.filterNot { label -> keysOf[label].orEmpty().any(shown) }

    private fun androidMissing(labels: Set<String>): List<String> {
        val keys = STRING.findAll(File(android, "res/values/strings.xml").readText()).groupBy({ it.groupValues[2].replace("\\'", "'") }, { it.groupValues[1] })
        val screens = File(android, "kotlin").text("kt")
        return missing(labels, keys) { key -> Regex("""R\.string\.$key\b""").containsMatchIn(screens) }
    }

    private fun iphoneMissing(labels: Set<String>): List<String> {
        val keys = SWIFT_WORD.findAll(File(iphone, "Words.swift").readText()).groupBy({ it.groupValues[2] }, { it.groupValues[1] })
        val screens = iphone.text("swift", except = "Words.swift")
        return missing(labels, keys) { key -> Regex("""\bWords\.$key\b""").containsMatchIn(screens) }
    }

    @Test
    fun everyLabelTheHelpNamesIsOnAnAndroidScreen() {
        assertTrue(labels(PhoneKind.Android).size > 10)
        assertEquals(emptyList(), androidMissing(labels(PhoneKind.Android)))
    }

    @Test
    fun everyLabelTheHelpNamesIsOnAnIphoneScreen() {
        assertTrue(labels(PhoneKind.Iphone).size > 10)
        assertEquals(emptyList(), iphoneMissing(labels(PhoneKind.Iphone)))
    }

    @Test
    fun aLabelThatIsNotOnAScreenIsCaught() {
        assertEquals(listOf("Fix my adapter"), androidMissing(setOf("Settings", "Fix my adapter")))
        assertEquals(listOf("Fix my adapter"), iphoneMissing(setOf("Settings", "Fix my adapter")))
    }

    private companion object {
        val QUOTED = Regex("\"([^\"]+)\"")
        val STRING = Regex("""<string name="(\w+)">(.*?)</string>""")
        val SWIFT_WORD = Regex("""static let (\w+) = "(.*)"""")
    }
}

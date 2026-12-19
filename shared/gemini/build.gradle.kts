plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
}

abstract class EmbedFixtures : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val fixtures: DirectoryProperty

    @get:OutputDirectory
    abstract val source: DirectoryProperty

    @TaskAction
    fun embed() {
        val root = fixtures.get().asFile
        val entries = root.walkTopDown().filter { it.isFile }.map { it.relativeTo(root).invariantSeparatorsPath to it.readText() }.sortedBy { it.first }
        val out = source.get().asFile.apply { deleteRecursively() }.resolve("app/otto/gemini/FixtureFiles.kt")
        out.parentFile.mkdirs()
        out.writeText(
            entries.joinToString(",\n", "package app.otto.gemini\n\ninternal val fixtureFiles: Map<String, String> = mapOf(\n", ",\n)\n") { (name, text) ->
                "    ${literal(name)} to ${literal(text)}"
            },
        )
    }

    private fun literal(text: String): String = text.map { char ->
        when (char) {
            '\\' -> "\\\\"
            '"' -> "\\\""
            '$' -> "\\$"
            '\n' -> "\\n"
            '\r' -> "\\r"
            '\t' -> "\\t"
            else -> char.toString()
        }
    }.joinToString("", "\"", "\"")
}

val embedFixtures = tasks.register<EmbedFixtures>("embedFixtures") {
    description = "Turns the files under src/commonTest/fixtures into a map that commonTest reads on every platform."
    fixtures = layout.projectDirectory.dir("src/commonTest/fixtures")
    source = layout.buildDirectory.dir("generated/fixtures/commonTest/kotlin")
}

tasks.matching { it.name.contains("lint", ignoreCase = true) }.configureEach { dependsOn(embedFixtures) }

kotlin {
    jvmToolchain(21)

    android {
        namespace = "app.otto.gemini"
        compileSdk = 36
        minSdk = 26
        withHostTest {}
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":shared:voice"))
            api(libs.kotlinx.serialization.json)
            implementation(libs.atomicfu)
        }
        commonTest {
            kotlin.srcDir(embedFixtures)
            dependencies {
                implementation(project(":shared:voicetest"))
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

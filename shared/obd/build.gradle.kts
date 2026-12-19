plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
}

kotlin {
    jvmToolchain(21)

    android {
        namespace = "app.otto.obd"
        compileSdk = 36
        minSdk = 26
        withHostTest {}
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(project(":shared:model"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

val dtcTables = mapOf("sae-generic-codes" to "saeGenericCodesCsv", "maker-codes" to "makerCodesCsv")

val generateDtcTables = tasks.register("generateDtcTables") {
    val tables = dtcTables.map { (csv, name) -> layout.projectDirectory.file("dtc/$csv.csv") to name }
    val output = layout.buildDirectory.dir("generated/dtcTables")
    inputs.files(tables.map { it.first })
    outputs.dir(output)
    doLast {
        for ((csv, name) in tables) {
            val literal = csv.asFile.readText()
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\$", "\\\$")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
            val source = output.get().file("app/otto/obd/${name.replaceFirstChar(Char::uppercase)}.kt").asFile
            source.parentFile.mkdirs()
            source.writeText("package app.otto.obd\n\ninternal val $name = \"$literal\"\n")
        }
    }
}

kotlin.sourceSets.commonMain {
    kotlin.srcDir(generateDtcTables)
}

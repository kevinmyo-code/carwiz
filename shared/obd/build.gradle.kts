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

val generateSaeGenericCodes = tasks.register("generateSaeGenericCodes") {
    val csv = layout.projectDirectory.file("dtc/sae-generic-codes.csv")
    val output = layout.buildDirectory.dir("generated/saeGenericCodes")
    inputs.file(csv)
    outputs.dir(output)
    doLast {
        val literal = csv.asFile.readText()
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\$", "\\\$")
            .replace("\r", "\\r")
            .replace("\n", "\\n")
        val source = output.get().file("app/otto/obd/SaeGenericCodesCsv.kt").asFile
        source.parentFile.mkdirs()
        source.writeText("package app.otto.obd\n\ninternal val saeGenericCodesCsv = \"$literal\"\n")
    }
}

kotlin.sourceSets.commonMain {
    kotlin.srcDir(generateSaeGenericCodes)
}

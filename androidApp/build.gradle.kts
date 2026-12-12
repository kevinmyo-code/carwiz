import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.orNull?.let { load(it.reader()) }
}
val geminiApiKey: String = localProperties.getProperty("GEMINI_API_KEY")
    ?: providers.environmentVariable("GEMINI_API_KEY").orNull.orEmpty()
check(geminiApiKey.matches(Regex("[A-Za-z0-9._-]*"))) { "GEMINI_API_KEY holds characters an API key never has" }
if (geminiApiKey.isNotEmpty()) {
    tasks.configureEach { outputs.doNotCacheIf("its outputs can hold the Gemini key") { true } }
}

val releaseApk = "$path:packageRelease"
val releaseBundle = "$path:packageReleaseBundle"
val wholeBuild = "$path:build"
gradle.taskGraph.whenReady {
    val packsDemoRelease = hasTask(releaseBundle) || (hasTask(releaseApk) && !hasTask(wholeBuild))
    if (geminiApiKey.isBlank() && packsDemoRelease) {
        throw GradleException("A release build needs GEMINI_API_KEY in local.properties or the environment")
    }
}

android {
    namespace = "app.otto"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.otto"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiApiKey\"")
    }

    buildTypes {
        debug {
            ndk { abiFilters += "arm64-v8a" }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":shared:model"))
    implementation(project(":shared:obd"))
    implementation(project(":shared:garage"))
    implementation(project(":shared:voice"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.onnxruntime.android)
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.onnxruntime.jvm)
}

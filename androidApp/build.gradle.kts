import java.util.Properties
import com.android.build.api.variant.HostTestBuilder

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

if (file("google-services.json").exists()) {
    pluginManager.apply(libs.plugins.google.services.get().pluginId)
    pluginManager.apply(libs.plugins.firebase.crashlytics.get().pluginId)
}

val localProperties = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("local.properties")).asText.orNull?.let { load(it.reader()) }
}
fun setting(name: String): String = localProperties.getProperty(name) ?: providers.environmentVariable(name).orNull.orEmpty()

val anthropicApiKey: String = setting("ANTHROPIC_API_KEY")
check(anthropicApiKey.matches(Regex("[A-Za-z0-9_-]*"))) { "ANTHROPIC_API_KEY holds characters an Anthropic API key never has" }
val backendUrl: String = setting("OTTO_BACKEND_URL")
check(backendUrl.isEmpty() || backendUrl.matches(Regex("https://[A-Za-z0-9.-]+(:[0-9]+)?/?"))) { "OTTO_BACKEND_URL must be an https:// origin, got $backendUrl" }
val googleWebClientId: String = setting("OTTO_GOOGLE_WEB_CLIENT_ID")
check(googleWebClientId.isEmpty() || googleWebClientId.matches(Regex("[0-9]+-[a-z0-9]+\\.apps\\.googleusercontent\\.com"))) { "OTTO_GOOGLE_WEB_CLIENT_ID must be a Google Web client id such as 123-abc.apps.googleusercontent.com, got $googleWebClientId" }

val playVersionCode: Int = providers.gradleProperty("otto.versionCode").get().let { raw ->
    checkNotNull(raw.toIntOrNull()?.takeIf { it in 1..2_100_000_000 }) { "otto.versionCode must be a whole number from 1 to 2100000000, got $raw" }
}

val uploadKeySettings = listOf("ANDROID_UPLOAD_KEYSTORE_FILE", "ANDROID_UPLOAD_KEYSTORE_PASSWORD", "ANDROID_UPLOAD_KEY_ALIAS", "ANDROID_UPLOAD_KEY_PASSWORD")
    .associateWith(::setting)
val missingUploadKeySettings = uploadKeySettings.filterValues(String::isEmpty).keys

val releaseApk = "$path:packageRelease"
val releaseBundle = "$path:packageReleaseBundle"
val wholeBuild = "$path:build"
gradle.taskGraph.whenReady {
    val packsDemoRelease = hasTask(releaseBundle) || (hasTask(releaseApk) && !hasTask(wholeBuild))
    if (backendUrl.isEmpty() && packsDemoRelease) {
        throw GradleException("A release build needs OTTO_BACKEND_URL in local.properties or the environment")
    }
    if (missingUploadKeySettings.isNotEmpty() && hasTask(releaseBundle)) {
        throw GradleException("A release bundle must be signed with the upload key. Set ${missingUploadKeySettings.joinToString()} in local.properties or the environment. See docs/release.md.")
    }
}

android {
    namespace = "app.otto"
    compileSdk = 36

    defaultConfig {
        applicationId = providers.gradleProperty("otto.applicationId").get()
        minSdk = 26
        targetSdk = 36
        versionCode = playVersionCode
        versionName = providers.gradleProperty("otto.versionName").get()
        buildConfigField("String", "OTTO_BACKEND_URL", "\"$backendUrl\"")
        buildConfigField("String", "OTTO_GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
    }

    signingConfigs {
        if (missingUploadKeySettings.isEmpty()) {
            val (keystoreFile, keystorePassword, alias, aliasPassword) = uploadKeySettings.values.toList()
            create("upload") {
                storeFile = file(keystoreFile)
                storePassword = keystorePassword
                keyAlias = alias
                keyPassword = aliasPassword
            }
        }
    }

    buildTypes {
        debug {
            ndk { abiFilters += "arm64-v8a" }
        }
        release {
            signingConfig = signingConfigs.findByName("upload")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
    implementation(project(":shared:sync"))
    implementation(project(":shared:obd"))
    implementation(project(":shared:garage"))
    implementation(project(":shared:voice"))
    implementation(project(":shared:cartools"))
    implementation(project(":shared:graph"))
    implementation(project(":shared:bedrock"))
    implementation(project(":shared:cartesia"))
    implementation(project(":shared:backend"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.onnxruntime.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.messaging)
    implementation(libs.play.integrity)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.play.app.update)
    implementation(libs.mlkit.barcode)
    implementation(libs.mlkit.text)
    constraints {
        implementation(libs.androidx.fragment) { because("Play's app-update library brings a Fragment too old for registerForActivityResult") }
    }
    debugImplementation(libs.compose.ui.test.manifest)
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(project(":shared:anthropic"))
    testImplementation(project(":shared:voicetest"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.onnxruntime.jvm)
}

val releaseTests = "app.otto.release.*"

androidComponents {
    beforeVariants(selector().withBuildType("release")) { variant ->
        variant.hostTests[HostTestBuilder.UNIT_TEST_TYPE]?.enable = true
    }
}

tasks.matching { it.name == "testReleaseUnitTest" }.withType<Test>().configureEach {
    filter.includeTestsMatching(releaseTests)
}

val turnModelTests = "**/*GoldenTest.class"
val turnModelTestTask = "turnModelTest"

val gateDumpTest = "**/gates/GateDump.class"
val dumpGatesTask = "dumpGates"
val gateCases = rootProject.layout.projectDirectory.dir("tools/gates/cases")

val distilDumpTest = "**/gates/DistilDump.class"
val dumpDistilsTask = "dumpDistils"

val turnEndReplayTest = "**/onnx/TurnEndReplay.class"
val replayTurnEndsTask = "replayTurnEnds"

val simulateCallsTest = "**/sims/SimulateCalls.class"
val simulateCallsTask = "simulateCalls"
val talkToOttoTest = "**/sims/TalkToOtto.class"
val talkToOttoTask = "talkToOtto"
val simJourneys = rootProject.layout.projectDirectory.dir("tools/sims/journeys")
val simFeatures = rootProject.layout.projectDirectory.file("tools/sims/features.json")
val opusConsult = rootProject.layout.projectDirectory.file("backend/app/anthropic/opus_consult.rb")
val consultAsk = rootProject.layout.projectDirectory.file("backend/app/models/consult_ask.rb")
val promoCars = rootProject.layout.projectDirectory.dir("tools/promo")
val syncVectors = rootProject.layout.projectDirectory.file("tools/sync/vectors.json")
val androidSources = layout.projectDirectory.dir("src/main")
val iphoneSources = rootProject.layout.projectDirectory.dir("iosApp/Otto")
val simCases = providers.gradleProperty("otto.sims.dir").map { rootProject.layout.projectDirectory.dir(it) }.getOrElse(simJourneys)

class GateCasesFolder(@get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) val folder: Directory) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("-Dotto.gates.cases=${folder.asFile.absolutePath}")
}

class SimJourneysFolder(@get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) val folder: Directory) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("-Dotto.sims.journeys=${folder.asFile.absolutePath}")
}

class SimFeaturesFile(@get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE) val file: RegularFile) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("-Dotto.sims.features=${file.asFile.absolutePath}")
}

class ConsultSources(
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) val opus: RegularFile,
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) val ask: RegularFile,
) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("-Dotto.consult.opus=${opus.asFile.absolutePath}", "-Dotto.consult.ask=${ask.asFile.absolutePath}")
}

class PromoCarsFolder(@get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) val folder: Directory) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("-Dotto.promo.cars=${folder.asFile.absolutePath}")
}

class SyncVectorsFile(@get:InputFile @get:PathSensitive(PathSensitivity.NONE) val file: RegularFile) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("-Dotto.sync.vectors=${file.asFile.absolutePath}")
}

class ScreenSources(
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) val android: Directory,
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) val iphone: Directory,
) : CommandLineArgumentProvider {
    override fun asArguments() = listOf("-Dotto.screens.android=${android.asFile.absolutePath}", "-Dotto.screens.iphone=${iphone.asFile.absolutePath}")
}

tasks.withType<Test>().configureEach {
    if (name != turnModelTestTask) exclude(turnModelTests)
    if (name != dumpGatesTask) exclude(gateDumpTest)
    if (name != dumpDistilsTask) exclude(distilDumpTest)
    if (name != simulateCallsTask) exclude(simulateCallsTest)
    if (name != talkToOttoTask) exclude(talkToOttoTest)
    if (name != replayTurnEndsTask) exclude(turnEndReplayTest)
    jvmArgumentProviders += GateCasesFolder(gateCases)
    jvmArgumentProviders += SimJourneysFolder(if (name == simulateCallsTask || name == talkToOttoTask) simCases else simJourneys)
    jvmArgumentProviders += SimFeaturesFile(simFeatures)
    jvmArgumentProviders += ConsultSources(opusConsult, consultAsk)
    jvmArgumentProviders += PromoCarsFolder(promoCars)
    jvmArgumentProviders += SyncVectorsFile(syncVectors)
    jvmArgumentProviders += ScreenSources(androidSources, iphoneSources)
}

val turnModelTest = tasks.register<Test>(turnModelTestTask) {
    description = "Runs the golden tests that load the real turn models through ONNX Runtime, in a test JVM of their own."
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    val unitTest = tasks.named<Test>("testDebugUnitTest").get()
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    include(turnModelTests)
}

tasks.named("check") { dependsOn(turnModelTest) }

tasks.register<Test>(dumpGatesTask) {
    description = "Writes the request bodies of every case in tools/gates/cases, one for Claude Haiku 5.5 on Anthropic's API and one for its stand-in, Claude Haiku 4.5 on Amazon Bedrock, to build/gates, for tools/gates/run_gates.py."
    val unitTest = tasks.named<Test>("testDebugUnitTest").get()
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    include(gateDumpTest)
    systemProperty("otto.gates.out", rootProject.layout.buildDirectory.dir("gates").get().asFile.absolutePath)
    outputs.upToDateWhen { false }
    outputs.doNotCacheIf("it writes the gate bodies outside its own outputs") { true }
}

tasks.register<Test>(replayTurnEndsTask) {
    description = "Runs Otto's turn detector in real time over the clips of tools/bench/turn_end/run.py and writes when each turn ended."
    val unitTest = tasks.named<Test>("testDebugUnitTest").get()
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    include(turnEndReplayTest)
    systemProperty("otto.turnends.dir", rootProject.layout.buildDirectory.dir("turn_end_bench").get().asFile.absolutePath)
    providers.gradleProperty("otto.turnends.rounds").orNull?.let { systemProperty("otto.turnends.rounds", it) }
    outputs.upToDateWhen { false }
    outputs.doNotCacheIf("it writes its results outside its own outputs") { true }
}

tasks.register<Test>(dumpDistilsTask) {
    description = "Writes the Bedrock Converse distil request body of every case in tools/gates/distil_cases to build/distils, for tools/gates/run_distils.py."
    val unitTest = tasks.named<Test>("testDebugUnitTest").get()
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    include(distilDumpTest)
    systemProperty("otto.distils.cases", rootProject.layout.projectDirectory.dir("tools/gates/distil_cases").asFile.absolutePath)
    systemProperty("otto.distils.out", rootProject.layout.buildDirectory.dir("distils").get().asFile.absolutePath)
    outputs.upToDateWhen { false }
    outputs.doNotCacheIf("it writes the distil bodies outside its own outputs") { true }
}

tasks.register<JavaExec>("serveSimCar") {
    description = "Serves the simulated car in -Potto.car, tools/promo/xj_lean_vacuum_leak.json by default, as an ELM327 on 127.0.0.1:35000 for tools/promo/ble_bridge.py. See tools/promo/README.md."
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("app.otto.sims.SimCarServerKt")
    standardInput = System.`in`
    val car = providers.gradleProperty("otto.car").getOrElse("tools/promo/xj_lean_vacuum_leak.json")
    args(rootProject.layout.projectDirectory.file(car).asFile.absolutePath, providers.gradleProperty("otto.car.port").getOrElse("35000"))
}

fun Test.playCalls(callTest: String, settings: List<String>, needsYesTo: String?) {
    val unitTest = tasks.named<Test>("testDebugUnitTest").get()
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    include(callTest)
    val runner = name
    val approved = needsYesTo == null || providers.gradleProperty("otto.confirmSpend").isPresent
    doFirst {
        if (!approved) {
            throw GradleException("$runner $needsYesTo. Ask the owner first, with the estimated cost, then pass -Potto.confirmSpend. See docs/cloud-agents.md#ask-before-any-paid-run")
        }
    }
    settings.forEach { name -> providers.gradleProperty(name).orNull?.let { systemProperty(name, it) } }
    testLogging { showStandardStreams = true }
    outputs.upToDateWhen { false }
    outputs.doNotCacheIf("it plays live calls and writes outside its own outputs") { true }
}

tasks.register<Test>(simulateCallsTask) {
    description = "Runs every journey in tools/sims/journeys, or every case in the folder that -Potto.sims.dir names, as a typed call against Claude Haiku 5.5 on Anthropic's API, over a simulated car and the app's own garage. See tools/sims/README.md."
    playCalls(simulateCallsTest, listOf("otto.sims.runs", "otto.sims.only", "otto.sims.parallel"), needsYesTo = "bills the owner's Anthropic API key")
    environment("ANTHROPIC_API_KEY", anthropicApiKey)
    systemProperty("otto.sims.out", rootProject.layout.buildDirectory.dir("sims").get().asFile.absolutePath)
}

tasks.register<Test>(talkToOttoTask) {
    description = "Lets an owner outside the build type to Otto, one file for each turn, in every case of the folder that -Potto.sims.dir names, through Otto's backend as a phone does. -Potto.talk.scripted runs it free. -Potto.talk.forget only deletes the pretend phones that a killed run left. See tools/sims/README.md."
    val scripted = providers.gradleProperty("otto.talk.scripted")
    val forget = providers.gradleProperty("otto.talk.forget")
    playCalls(
        talkToOttoTest,
        listOf("otto.sims.only", "otto.talk.parallel", "otto.talk.turns", "otto.talk.waitMinutes", "otto.talk.capUsd", "otto.talk.scripted"),
        needsYesTo = "spends the owner's money and registers pretend phones on the live server".takeUnless { scripted.isPresent || forget.isPresent },
    )
    val out = providers.gradleProperty("otto.talk.out").getOrElse("build/talks")
    systemProperty("otto.talk.out", rootProject.layout.projectDirectory.dir(out).asFile.absolutePath)
    forget.orNull?.let { systemProperty("otto.talk.forget", rootProject.layout.projectDirectory.dir(it).asFile.absolutePath) }
}

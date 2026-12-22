plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "OttoShared"
            isStatic = true
            export(project(":shared:backend"))
            export(project(":shared:model"))
            export(project(":shared:sync"))
            export(project(":shared:voice"))
        }
    }

    sourceSets {
        iosMain.dependencies {
            api(project(":shared:backend"))
            api(project(":shared:model"))
            api(project(":shared:sync"))
            api(project(":shared:voice"))
            implementation(project(":shared:cartools"))
            implementation(project(":shared:graph"))
            implementation(project(":shared:bedrock"))
            implementation(project(":shared:cartesia"))
            implementation(libs.atomicfu)
        }
    }
}

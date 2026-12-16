pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "otto"

include(":androidApp", ":shared:model", ":shared:obd", ":shared:garage", ":shared:voice", ":shared:cartools", ":shared:gemini", ":shared:backend", ":shared:ios")

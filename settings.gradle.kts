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

include(":androidApp", ":shared:model", ":shared:sync", ":shared:obd", ":shared:garage", ":shared:voice", ":shared:voicetest", ":shared:cartools", ":shared:graph", ":shared:anthropic", ":shared:bedrock", ":shared:cartesia", ":shared:backend", ":shared:ios")

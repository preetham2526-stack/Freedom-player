pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
rootProject.name = "Freedom Player"
include(":app", ":core-ui")
include(":core-playback")
include(":core-network")
include(":core-data")
include(":feature-browser")
include(":feature-player")
include(":feature-network-storage")

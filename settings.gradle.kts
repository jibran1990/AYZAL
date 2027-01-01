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
rootProject.name = "AYZAL"
include(
    ":app",
    ":core",
    ":core-ui",
    ":core-network",
    ":core-database",
    ":core-player",
    ":core-metadata",
    ":provider-api",
    ":provider-stremio",
    ":provider-nuvio",
    ":provider-cloudstream",
    ":provider-manager",
    ":feature-home",
    ":feature-search",
    ":feature-details",
    ":feature-player",
    ":feature-library",
    ":feature-settings",
    ":feature-profiles",
)

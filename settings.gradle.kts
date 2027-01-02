pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

rootProject.name = "ayzal"

include(":app")
include(":core")
include(":core-ui")
include(":core-network")
include(":core-database")
include(":provider-api")
include(":provider-nuvio")
include(":provider-stremio")
include(":provider-cloudstream")
include(":provider-manager")
include(":provider-update")
include(":feature-home")
include(":feature-search")
include(":feature-details")
include(":feature-library")
include(":feature-settings")
include(":feature-profiles")
include(":core-sync")
include(":core-auth")
include(":core-qrcode")
include(":core-catalog")
include(":core-buffer")
include(":core-subtitle")
include(":core-skip")
include(":core-display")
include(":core-trailer")
include(":core-preview")
include(":core-player")
include(":core-catalogue")
include(":feature-catalogue")
include(":feature-updates")
include(":core-account")
include(":core-sync-engine")
include(":feature-accounts")
include(":feature-sync")
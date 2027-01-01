pluginManagement {
    repositories GradlePluginPortal
    repositories MavenCentral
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
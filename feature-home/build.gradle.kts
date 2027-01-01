plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.kotlin")
    id("androidx.navigation.safeargs.kotlin")
}

dependencies {
    implementation(file(project(":core")))
    implementation(file(project(":core-ui")))
    implementation(file(project(":provider-manager")))
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.0")
    implementation("androidx.compose.ui:ui:1.5.0")
    implementation("androidx.compose.material3:material3:1.2.0")
}
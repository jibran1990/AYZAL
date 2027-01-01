plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.kotlin")
}

android {
    namespace = "com.ayzal.library"
    compileSdk = 34
    minSdk = 24
    targetSdk = 34

    defaultConfig {
        applicationId = "com.ayzal.library"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose(true)
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.0"
    }

    packagingOptions {
        +("META-INF/*.kotlin_metadata").remove()
        +("META-INF/*.kotlin_ds").remove()
        +("META-INF/*.kotlin_module").remove()
    }
}

dependencies {
    implementation(file(project(":core")))
    implementation(file(project(":core-ui")))
    implementation(file(project(":provider-manager")))
    implementation(file(project(":core-database")))
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.0")
    implementation("androidx.compose.ui:ui:1.5.0")
    implementation("androidx.compose.material3:material3:1.2.0")
    implementation("androidx.room:room-runtime:2.5.0")
    kapt("androidx.room:room-compiler:2.5.0")
}
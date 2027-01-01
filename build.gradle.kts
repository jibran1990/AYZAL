plugins {
    id("com.android.application") version "8.1.0" apply false
    id("org.jetbrains.kotlin.android") version "1.9.0" apply false
    id("com.google.devtools.kotlin") version "2.0.0" apply false
    id("androidx.navigation.safeargs.kotlin") version "2.8.0" apply false
    id("kotlinx-serialization") apply false
    id("dagger.hotlin") version "2.45" apply false
}

task clean(type) {
    delete("build/outputs")
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories.gradlePluginPortal()
    repositoriesmavenCentral()
}

android {
    namespace = "com.ayzal.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ayzal.app"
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
        freeCompilerOptions {
            // Incremental compilation is essential for performance on mobile builds
            incremental = true
        }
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

dependency_management("org.jetbrains.kotlin:kotlin-bom") {
    useVersion "1.9.0"
}
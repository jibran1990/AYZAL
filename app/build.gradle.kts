plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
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
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.0"
        // Optimize Compose compilation for smaller size
        kotlinCompilerConfiguration {
            freeCompilerArgs += listOf(
                "-Xskip-prerelease-check",
                "-Xopt-in=kotlin.RequiresOptIn"
            )
        }
    }

    packaging {
        resources {
            excludes.add("META-INF/*.kotlin_metadata")
            excludes.add("META-INF/*.kotlin_ds")
            excludes.add("META-INF/*.kotlin_module")
            excludes.add("META-INF/*.version")
        }
    }

    // Build types with optimization
    buildTypes {
        release {
            minifyEnabled true
            shrinkResources true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            minifyEnabled false
            shrinkResources false
        }
    }

    // Use vector drawables for smaller APK
    buildTypes.all {
        it.isVectorDrawablesUsageEnabled = true
    }

    // Split APKs by ABI for smaller downloads
    splits {
        abi {
            enable true
            reset()
            include "armeabi-v7a", "arm64-v8a", "x86", "x86_64"
            universalApk false
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.0")
    implementation("androidx.activity:activity-ktx:1.7.2")
    implementation("androidx.fragment:fragment-ktx:1.6.2")
    implementation("androidx.compose.ui:ui:1.5.0")
    implementation("androidx.compose.material3:material3:1.2.0")
    implementation("androidx.compose.ui:ui-tooling-preview:1.5.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.0")
    implementation("androidx.room:room-runtime:2.5.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation(project(":core-sync"))
    implementation(project(":core-auth"))
    implementation(project(":core-qrcode"))
    implementation(project(":core-catalog"))
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.4")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}
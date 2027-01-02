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
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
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
    implementation(project(":core-buffer"))
    implementation(project(":core-subtitle"))
    implementation(project(":core-skip"))
    implementation(project(":core-display"))
    implementation(project(":provider-update"))
    implementation(project(":core-trailer"))
    implementation(project(":core-preview"))
    implementation(project(":core-catalogue"))
    implementation(project(":feature-catalogue"))
    implementation(project(":feature-home"))
    implementation(project(":feature-search"))
    implementation(project(":feature-details"))
    implementation(project(":feature-library"))
    implementation(project(":feature-updates"))
    implementation(project(":core-account"))
    implementation(project(":core-sync-engine"))
    implementation(project(":feature-accounts"))
    implementation(project(":feature-sync"))
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.4")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}
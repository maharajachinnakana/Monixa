import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.monixa.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.monixa.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 33
        versionName = "1.5.0"
    }
    // Fixed debug keystore in the repo so every GitHub Actions build signs with the
    // SAME key. Without this, each runner generates its own debug key and Android
    // refuses to update the installed app ("App not installed").
    // Debug key only — never use for a Play Store release build.
    signingConfigs {
        create("monixaDebug") {
            // Keystore is stored base64-encoded in the repo (debug.keystore.b64) and
            // decoded here at build time, so the binary key survives GitHub pushes.
            val decodedKeystore = file("$buildDir/debug.keystore")
            decodedKeystore.parentFile.mkdirs()
            decodedKeystore.writeBytes(
                Base64.getDecoder().decode(file("debug.keystore.b64").readText().trim())
            )
            storeFile = decodedKeystore
            storePassword = "android"
            keyAlias = "monixa-debug"
            keyPassword = "android"
        }
    }
    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("monixaDebug")
        }
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        // The offline-AI library is built with a newer Kotlin than this project; allow reading it.
        freeCompilerArgs += listOf("-Xskip-metadata-version-check")
    }
    // Teaching packs live once in /packs at the repo root and are copied into the APK.
    sourceSets {
        getByName("main") {
            assets.srcDirs("$rootDir/packs")
        }
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    // Offline AI runtime (on-device language model). Version pinned so builds are repeatable.
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.18.0")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

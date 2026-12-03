// Build file for the actual app module.
plugins {
    alias(libs.plugins.android.application) // makes this an Android app (Kotlin built in)
    alias(libs.plugins.kotlin.compose)      // the Jetpack Compose compiler
}

// One place to bump the version. versionCode must increase with every release you
// publish (Android refuses to "update" to a lower code); versionName is what users see.
val appVersionName = "1.0.0"
val appVersionCode = 1

// Output files are named e.g. WiFiScope-1.0.0-release.apk instead of app-release.apk.
base {
    archivesName = "WiFiScope-$appVersionName"
}

// Release signing. The key NEVER lives in the repo: it comes from environment variables
// (GitHub Actions secrets in CI, or your shell locally). If they're missing, the release
// build is simply left unsigned, so anyone can still build the project.
val keystorePath: String? = providers.environmentVariable("WIFISCOPE_KEYSTORE_PATH").orNull
fun env(name: String): String? = providers.environmentVariable(name).orNull

android {
    namespace = "app.wifiscope"

    // Android API we compile against (newest APIs visible). Android now ships "minor"
    // API releases; Compose 1.13 needs at least 37.1, so we use 37.2.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "app.wifiscope"
        minSdk = 26      // Android 8.0 — oldest device we support
        targetSdk = 36   // Android behaviour we've been tested against
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = env("WIFISCOPE_KEYSTORE_PASSWORD")
                keyAlias = env("WIFISCOPE_KEY_ALIAS")
                keyPassword = env("WIFISCOPE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // Different app ID → debug and release can be installed side by side.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            // R8: removes unused code (e.g. thousands of unused icons), shortens names and
            // optimises bytecode. This is the single biggest speed + size win for Compose.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (keystorePath != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    // Applies Baseline Profiles (ours + the ones Compose ships) on devices that didn't
    // install from the Play Store — e.g. an APK downloaded from GitHub Releases.
    implementation(libs.androidx.profileinstaller)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
}

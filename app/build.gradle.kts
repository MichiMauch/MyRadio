import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Release signing credentials are kept out of this (public) repository: they live
// in local.properties, which is gitignored, or in an environment variable for CI.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun signingSecret(envName: String, propertyName: String): String? =
    System.getenv(envName) ?: localProperties.getProperty(propertyName)

val keystoreFile = rootProject.file("keystore.jks")
val keystorePassword = signingSecret("KEYSTORE_PASSWORD", "keystore.password")
val keyAliasName = signingSecret("KEY_ALIAS", "key.alias")
val keyPasswordValue = signingSecret("KEY_PASSWORD", "key.password")

// Without the keystore and its credentials the project still configures and builds
// (debug, tests, lint) — only the signed release build is unavailable.
val canSignRelease = keystoreFile.exists() &&
    keystorePassword != null && keyAliasName != null && keyPasswordValue != null

android {
    namespace = "com.example.myradio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.myradio"
        minSdk = 26
        targetSdk = 35
        versionCode = 10500
        versionName = "1.5.0"
    }

    signingConfigs {
        if (canSignRelease) {
            create("release") {
                storeFile = keystoreFile
                storePassword = keystorePassword
                keyAlias = keyAliasName
                keyPassword = keyPasswordValue
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // Compose
    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)

    // Media3
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)
    implementation(libs.media3.ui)
    implementation(libs.media3.cast)
    implementation(libs.play.services.cast.framework)

    // Image loading
    implementation(libs.coil.compose)

    // Lifecycle
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.ktx)

    // Core
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)

    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // Drag & Drop
    implementation(libs.reorderable)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
}

plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
}

val updateSigningStore = System.getenv("WIKITOONS_KEYSTORE")?.takeIf { it.isNotBlank() }
val updateSigningConfigured = updateSigningStore != null

android {
    namespace = "app.wikitoons"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.wikitoons"
        minSdk = 26
        targetSdk = 36
        versionCode = 17
        versionName = "0.1.0-alpha.17"
        buildConfigField(
            "String",
            "PARSERS_BUNDLE_URL",
            "\"https://github.com/Kotatsu-Redo/kotatsu-parsers-redo/releases/download/parsers-bundle\"",
        )
        buildConfigField(
            "String",
            "PARSERS_BUNDLE_KEY",
            "\"MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEA4WroqfxGfT+ObvS1ZrFVeTv3fV5kpS6j2CofE+USn0HsGaHAe0t70RdjBlNhOEDCyF8c/49w4S2IXQYpU5paA==\"",
        )
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
            freeCompilerArgs.add("-opt-in=org.koitharu.kotatsu.parsers.DirectParsersAccess")
        }
    }

    signingConfigs {
        create("updates") {
            if (updateSigningConfigured) {
                storeFile = file(requireNotNull(updateSigningStore))
                storePassword = System.getenv("WIKITOONS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("WIKITOONS_KEY_ALIAS")
                keyPassword = System.getenv("WIKITOONS_KEY_PASSWORD")
                storeType = "PKCS12"
            }
        }
    }

    buildTypes {
        debug {
            if (updateSigningConfigured) signingConfig = signingConfigs.getByName("updates")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (updateSigningConfigured) signingConfig = signingConfigs.getByName("updates")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation("com.squareup.okhttp3:okhttp:5.3.2")
    implementation("com.squareup.okio:okio:3.17.0")
    implementation("com.github.clquwu:kotatsu-parsers-redo:3432a85ac0") {
        exclude(group = "org.json", module = "json")
    }
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation(platform("androidx.compose:compose-bom:2025.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.work:work-runtime-ktx:2.10.3")
    implementation("io.coil-kt.coil3:coil-compose:3.4.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.4.0")
    implementation("androidx.palette:palette-ktx:1.0.0")
    implementation("com.vanniktech:android-image-cropper:4.7.0")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    testImplementation("junit:junit:4.13.2")
}

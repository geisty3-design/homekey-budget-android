plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.geist.homekey.wearapp"
    compileSdk = 35

    defaultConfig {
        // Isolated Watch package ID so downloading or tapping the Watch APK on a phone NEVER overwrites HomeKey phone app
        applicationId = "com.geist.homekey.watch"
        minSdk = 30
        targetSdk = 35
        versionCode = 41000
        versionName = "4.10.0"
    }

    val envKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH") ?: ""
    val envKeystoreFile = if (envKeystorePath.isNotBlank()) file(envKeystorePath) else file("nonexistent.jks")
    val bundledOtaKeystore = file("../app/keystore/homekey-ota.jks")

    val useEnvKeystore = envKeystoreFile.exists()
    val activeKeystoreFile = when {
        useEnvKeystore -> envKeystoreFile
        bundledOtaKeystore.exists() -> bundledOtaKeystore
        else -> null
    }
    val activeKeystorePass = if (useEnvKeystore) {
        System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: ""
    } else {
        "homekeypixel"
    }
    val activeKeyAlias = if (useEnvKeystore) {
        System.getenv("ANDROID_KEY_ALIAS") ?: "homekey-key"
    } else {
        "homekeyota"
    }

    signingConfigs {
        create("release") {
            if (activeKeystoreFile != null) {
                storeFile = activeKeystoreFile
                storePassword = activeKeystorePass
                keyAlias = activeKeyAlias
                keyPassword = activeKeystorePass
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (activeKeystoreFile != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Pixel Watch 4 Tile & Watch-Face Complications
    implementation("androidx.wear.tiles:tiles:1.4.0")
    implementation("androidx.wear.protolayout:protolayout:1.2.0")
    implementation("androidx.wear.protolayout:protolayout-expression:1.2.0")
    implementation("com.google.guava:guava:32.1.3-android")
    implementation("androidx.wear.watchface:watchface-complications-data-source-ktx:1.2.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

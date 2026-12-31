plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.geist.homekey"
    compileSdk = 35

    val rawPlaidCid = (System.getenv("PLAID_CLIENT_ID") ?: "").trim()
    val rawPlaidSec = (System.getenv("PLAID_SECRET") ?: "").trim()
    val xorMaskBytes = byteArrayOf(0x5A, 0x3C, 0x71, 0x19, 0x6E, 0x43, 0x2D, 0x77, 0x14, 0x68, 0x51, 0x2B)
    fun xorEncodeHex(input: String): String {
        if (input.isBlank()) return ""
        val bytes = input.toByteArray(Charsets.UTF_8)
        return bytes.indices.joinToString("") { idx ->
            val masked = (bytes[idx].toInt() and 0xFF) xor (xorMaskBytes[idx % xorMaskBytes.size].toInt() and 0xFF)
            "%02x".format(masked)
        }
    }
    val maskHex = xorMaskBytes.joinToString("") { "%02x".format(it.toInt() and 0xFF) }

    defaultConfig {
        applicationId = "com.geist.homekey"
        minSdk = 26
        targetSdk = 35
        versionCode = 41000
        versionName = "4.10.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "PLAID_CID_XOR", "\"${xorEncodeHex(rawPlaidCid)}\"")
        buildConfigField("String", "PLAID_SEC_XOR", "\"${xorEncodeHex(rawPlaidSec)}\"")
        buildConfigField("String", "PLAID_XOR_MASK", "\"$maskHex\"")
    }

    val envKeystorePath = System.getenv("ANDROID_KEYSTORE_PATH") ?: ""
    val envKeystoreFile = if (envKeystorePath.isNotBlank()) file(envKeystorePath) else file("nonexistent.jks")
    val bundledOtaKeystore = file("keystore/homekey-ota.jks")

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
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Room native SQLite for 100% offline-first storage
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // Pixel Face / Fingerprint Biometric Vault Lock
    implementation("androidx.biometric:biometric:1.1.0")

    // On-device Camera & Photo OCR for Receipts and 3-Page Loan Estimates
    implementation("com.google.mlkit:text-recognition:16.0.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

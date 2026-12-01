plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.arbdevai.slauncher"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.arbdevai.slauncher"
        minSdk = 30
        targetSdk = 36
        versionCode = 10000
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
            isUniversalApk = true
        }
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("SAPAY_KEYSTORE") ?: System.getenv("RELEASE_KEYSTORE")
            if (keystorePath != null && file(keystorePath).exists()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD") ?: System.getenv("SAPAY_STORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS") ?: System.getenv("SAPAY_KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD") ?: System.getenv("SAPAY_KEY_PASSWORD")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            // R8/minify TETAP MATI di v1.0.0 (keputusan Fase 4, lihat
            // docs/STATE.md): rilis produksi pertama, dan kegagalan
            // R8 (keep rule hilang untuk Hilt/Room/serialization/
            // Backdrop/DeviceAdminReceiver) hanya terlihat saat
            // runtime di HP, bukan di CI. proguard-rules.pro berisi
            // draf keep rules untuk penyalaan nanti setelah smoke
            // test hijau di kedua HP.
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            applicationIdSuffix = ".debug"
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
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore)

    // Serialization (dipakai BackupManager + WidgetModels/WidgetPlacementStore)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    // Dependency injection (Hilt)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)

    // Persistence (Room)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Liquid Glass engine (Kyant0 Backdrop, dipakai penuh di Fase 2)
    implementation(libs.backdrop)

    // In-app updater: Retrofit untuk GitHub Release API, OkHttp untuk
    // streaming unduhan, WorkManager untuk cek berkala harian.
    // okhttp-logging-interceptor sengaja TIDAK ditambahkan sebagai
    // dependensi: tidak dibutuhkan dan tidak boleh aktif di release.
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization.converter)
    implementation(libs.okhttp)
    implementation(libs.work.runtime.ktx)
}

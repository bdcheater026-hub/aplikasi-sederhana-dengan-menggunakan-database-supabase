plugins {
    alias(libs.plugins.android.application)   // plugin aplikasi Android
    alias(libs.plugins.kotlin.compose)        // plugin Jetpack Compose (tampilan)
    alias(libs.plugins.kotlin.serialization)  // plugin untuk mengubah JSON <-> object Kotlin
}

android {
    namespace = "com.example.apliksidatabsesupabase"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.apliksidatabsesupabase"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // ----- Tampilan (Jetpack Compose) -----
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)

    // ----- ViewModel & Coroutines (proses di background) -----
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    // ----- Koneksi ke backend Cloudflare Workers (REST API) -----
    implementation(libs.retrofit.core)                  // library HTTP client
    implementation(libs.retrofit.kotlinx.serialization) // konversi JSON otomatis
    implementation(libs.okhttp.core)
    implementation(libs.kotlinx.serialization.json)

    // ----- Simpan pengaturan kecil (nama & filter) di HP -----
    implementation(libs.androidx.datastore.preferences)

    // ----- Testing -----
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

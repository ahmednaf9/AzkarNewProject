plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.nafady.azkarmuslim"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.nafady.azkarmuslim"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }
    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("AZKAR_KEYSTORE_PATH") ?: error("AZKAR_KEYSTORE_PATH is not configured"))
            storePassword = System.getenv("AZKAR_KEYSTORE_PASSWORD") ?: error("AZKAR_KEYSTORE_PASSWORD is not configured")
            keyAlias = System.getenv("AZKAR_KEY_ALIAS") ?: error("AZKAR_KEY_ALIAS is not configured")
            keyPassword = System.getenv("AZKAR_KEY_PASSWORD") ?: error("AZKAR_KEY_PASSWORD is not configured")
        }
    }
    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

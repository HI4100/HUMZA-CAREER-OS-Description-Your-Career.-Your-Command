import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val hcoLocalProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) localFile.inputStream().use { load(it) }
}
fun hcoBuildConfigString(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

val hcoSupabaseUrl = providers.gradleProperty("HCO_SUPABASE_URL").orNull
    ?: hcoLocalProperties.getProperty("HCO_SUPABASE_URL")
    ?: System.getenv("HCO_SUPABASE_URL")
    ?: "https://qloumbptrwwgxttazmtn.supabase.co"
// Publishable keys are designed for client apps; row-level security protects user data.
val hcoSupabasePublishableKey = providers.gradleProperty("HCO_SUPABASE_PUBLISHABLE_KEY").orNull
    ?: hcoLocalProperties.getProperty("HCO_SUPABASE_PUBLISHABLE_KEY")
    ?: System.getenv("HCO_SUPABASE_PUBLISHABLE_KEY")
    // Backwards compatibility for local builds configured with the old property name.
    ?: providers.gradleProperty("HCO_SUPABASE_ANON_KEY").orNull
    ?: hcoLocalProperties.getProperty("HCO_SUPABASE_ANON_KEY")
    ?: System.getenv("HCO_SUPABASE_ANON_KEY")
    ?: "sb_publishable_qt2nHHKFXBqbC63-sgAAHg_aVx_zqs6"

android {
    namespace = "com.krypticslade.humzacareer"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.krypticslade.humzacareer"
        minSdk = 26
        targetSdk = 35
        versionCode = 7
        versionName = "4.0.1"
        buildConfigField("String", "HCO_SUPABASE_URL", hcoBuildConfigString(hcoSupabaseUrl))
        buildConfigField("String", "HCO_SUPABASE_PUBLISHABLE_KEY", hcoBuildConfigString(hcoSupabasePublishableKey))
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        debug { }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.08.00"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("org.jsoup:jsoup:1.24.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("junit:junit:4.13.2")
    // The Android SDK ships mocked org.json methods to local JVM tests; use the real parser here.
    testImplementation("org.json:json:20260814")
}

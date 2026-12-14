plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
val workerUrl = providers.gradleProperty("ARCHIVE_WORKER_URL")
    .orElse(providers.environmentVariable("ARCHIVE_WORKER_URL"))
    .getOrElse("https://archive-r2-api.unpainllama.workers.dev")
val escapedWorkerUrl = workerUrl.replace("\\", "\\\\").replace("\"", "\\\"")
android {
    namespace = "com.unpainllama.archive"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.unpainllama.archive"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "0.3"
        buildConfigField("String", "WORKER_BASE_URL", "\"$escapedWorkerUrl\"")
    }
    buildTypes { release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt")) } }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
}

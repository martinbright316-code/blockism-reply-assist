plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "app.blockism.replyassist"
    compileSdk = 34
    defaultConfig {
        applicationId = "app.blockism.replyassist"; minSdk = 26; targetSdk = 34; versionCode = 2; versionName = "0.2"
        ndk { abiFilters += listOf("arm64-v8a") } // most phones; keeps the APK smaller
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("org.apache.commons:commons-compress:1.26.2")
}

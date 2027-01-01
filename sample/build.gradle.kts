plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.apptrace.sample"
    compileSdk = rootProject.extra["apptraceCompileSdk"] as Int

    defaultConfig {
        applicationId = "com.apptrace.sample"
        minSdk = rootProject.extra["apptraceMinSdk"] as Int
        targetSdk = rootProject.extra["apptraceTargetSdk"] as Int
        versionCode = rootProject.extra["apptraceVersionCode"] as Int
        versionName = rootProject.extra["apptraceVersionName"] as String
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = rootProject.extra["apptraceJavaVersion"] as JavaVersion
        targetCompatibility = rootProject.extra["apptraceJavaVersion"] as JavaVersion
    }

    kotlinOptions {
        jvmTarget = (rootProject.extra["apptraceJavaVersion"] as JavaVersion).toString()
    }
}

dependencies {
    debugImplementation(project(":apptrace"))
    debugImplementation(project(":feature:inspector"))
    debugImplementation(project(":feature:webview"))
    debugImplementation(project(":feature:mockstudio"))
    releaseImplementation(project(":apptrace-no-op"))
    implementation(project(":core:ui"))
    implementation(libs.androidx.webkit)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
}

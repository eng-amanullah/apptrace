plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.apptrace.feature.mockstudio"
    compileSdk = rootProject.extra["apptraceCompileSdk"] as Int
    resourcePrefix = "apptrace_mock_studio_"

    defaultConfig {
        minSdk = rootProject.extra["apptraceMinSdk"] as Int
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
    api(project(":feature:inspector"))
    implementation(libs.androidx.webkit)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}

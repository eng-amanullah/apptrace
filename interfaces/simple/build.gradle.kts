plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.apptrace.interfaces.simple"
    compileSdk = rootProject.extra["apptraceCompileSdk"] as Int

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
    api(project(":interfaces:classic:classic-inspector"))
    api(project(":interfaces:simple:simple-common"))
    implementation(project(":interfaces:simple:simple-feed"))
    implementation(project(":interfaces:simple:simple-detail"))
    implementation(project(":interfaces:simple:simple-mock"))
    implementation(project(":interfaces:simple:simple-db"))
    implementation(project(":interfaces:simple:simple-curl"))
    implementation(project(":interfaces:simple:simple-logcat"))
    implementation(project(":interfaces:simple:simple-leaks"))
    implementation(project(":interfaces:simple:simple-profiler"))
    implementation(project(":interfaces:simple:simple-tools"))
    implementation(project(":interfaces:simple:simple-settings"))
    implementation(project(":interfaces:classic:classic-leaks"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core.ktx)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.apptrace.interfaces.classic"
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
    api(project(":interfaces:classic:classic-feed"))
    api(project(":interfaces:classic:classic-mock"))
    api(project(":interfaces:classic:classic-db"))
    api(project(":interfaces:classic:classic-curl"))
    api(project(":interfaces:classic:classic-settings"))
    api(project(":interfaces:classic:classic-detail"))
    api(project(":interfaces:classic:classic-logcat"))
    api(project(":interfaces:classic:classic-leaks"))
    api(project(":interfaces:classic:classic-profiler"))
    api(project(":interfaces:classic:classic-tools"))
    api(project(":interfaces:classic:classic-recomposition"))
    api(project(":interfaces:classic:classic-lifecycle"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)

    testImplementation(libs.junit)
}

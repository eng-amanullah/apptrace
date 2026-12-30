plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.apptrace.feature"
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
    api(project(":feature:inspector"))
    api(project(":feature:feed"))
    api(project(":feature:mock"))
    api(project(":feature:db"))
    api(project(":feature:curl"))
    api(project(":feature:settings"))
    api(project(":feature:detail"))
    api(project(":feature:logcat"))
    api(project(":feature:leaks"))
    api(project(":feature:profiler"))
    api(project(":feature:tools"))
    api(project(":feature:recomposition"))
    api(project(":feature:lifecycle"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)

    testImplementation(libs.junit)
}

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = rootProject.extra["apptraceJavaVersion"] as JavaVersion
    targetCompatibility = rootProject.extra["apptraceJavaVersion"] as JavaVersion
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.fromTarget((rootProject.extra["apptraceJavaVersion"] as JavaVersion).toString()))
    }
}

dependencies {
    api(project(":core:common"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

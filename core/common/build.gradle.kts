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

// Generates AppTraceVersion.NAME from the root version (gradle.properties) so Kotlin code never hardcodes it.
val generatedVersionDir = layout.buildDirectory.dir("generated/apptraceVersion/main")
val generateAppTraceVersion by tasks.registering {
    description = "Generates the AppTraceVersion.kt file with the current version name"
    val versionName = rootProject.extra["apptraceVersionName"] as String
    val publishGroupId = rootProject.extra["apptraceGroup"] as String
    inputs.property("versionName", versionName)
    inputs.property("publishGroupId", publishGroupId)
    outputs.dir(generatedVersionDir)
    doLast {
        val file = generatedVersionDir.get().asFile
            .resolve("com/apptrace/core/common/version/AppTraceVersion.kt")
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package com.apptrace.core.common.version
            |
            |object AppTraceVersion {
            |    const val NAME = "$versionName"
            |    const val GROUP = "$publishGroupId"
            |}
            |""".trimMargin()
        )
    }
}

sourceSets["main"].kotlin.srcDir(generatedVersionDir)

tasks.named("compileKotlin") {
    dependsOn(generateAppTraceVersion)
}

tasks.matching { it.name == "sourcesJar" || it.name == "kotlinSourcesJar" }.configureEach {
    dependsOn(generateAppTraceVersion)
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
}

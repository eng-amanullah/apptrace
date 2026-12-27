plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-gradle-plugin`
}

java {
    sourceCompatibility = rootProject.extra["apptraceJavaVersion"] as JavaVersion
    targetCompatibility = rootProject.extra["apptraceJavaVersion"] as JavaVersion
}

kotlin {
    jvmToolchain((rootProject.extra["apptraceJavaVersion"] as JavaVersion).majorVersion.toInt())
}

gradlePlugin {
    plugins {
        create("apptraceComposeTracker") {
            id = "com.apptrace.compose-tracker"
            implementationClass = "com.apptrace.composeplugin.AppTraceComposeTrackerPlugin"
        }
    }
}

dependencies {
    compileOnly("com.android.tools.build:gradle-api:${libs.versions.agp.get()}")
    implementation("org.ow2.asm:asm:9.7.1")
    testImplementation(libs.junit)
}

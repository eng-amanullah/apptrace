import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

val publishGroupId: String =
    (findProperty("GROUP") as? String)
        ?: System.getenv("GROUP")
        ?: (findProperty("APPTRACE_GROUP") as String)

val publishVersionName: String =
    (findProperty("VERSION") as? String)
        ?: System.getenv("VERSION")
        ?: (findProperty("APPTRACE_VERSION_NAME") as String)

// Shared with subprojects (SDK levels, Java toolchain, version, generated AppTraceVersion in core:common).
extra["apptraceGroup"] = publishGroupId
extra["apptraceVersionName"] = publishVersionName
extra["apptraceVersionCode"] = (findProperty("APPTRACE_VERSION_CODE") as String).toInt()
extra["apptraceCompileSdk"] = (findProperty("APPTRACE_COMPILE_SDK") as String).toInt()
extra["apptraceMinSdk"] = (findProperty("APPTRACE_MIN_SDK") as String).toInt()
extra["apptraceTargetSdk"] = (findProperty("APPTRACE_TARGET_SDK") as String).toInt()
extra["apptraceJavaVersion"] = JavaVersion.toVersion((findProperty("APPTRACE_JAVA_VERSION") as String).toInt())

subprojects {
    val publishArtifactId = path.removePrefix(":").replace(":", "-")

    pluginManager.withPlugin("com.android.library") {
        pluginManager.apply("maven-publish")
        group = publishGroupId
        version = publishVersionName

        extensions.configure<LibraryExtension> {
            publishing {
                singleVariant("release") {
                    withSourcesJar()
                }
            }
        }

        afterEvaluate {
            extensions.configure<PublishingExtension> {
                publications {
                    create<MavenPublication>("release") {
                        from(components["release"])
                        groupId = publishGroupId
                        artifactId = publishArtifactId
                        version = publishVersionName
                    }
                }
            }
        }
    }

    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        pluginManager.apply("maven-publish")
        group = publishGroupId
        version = publishVersionName

        extensions.configure<JavaPluginExtension> {
            withSourcesJar()
        }

        afterEvaluate {
            extensions.configure<PublishingExtension> {
                publications {
                    create<MavenPublication>("release") {
                        from(components["java"])
                        groupId = publishGroupId
                        artifactId = publishArtifactId
                        version = publishVersionName
                    }
                }
            }
        }
    }
}

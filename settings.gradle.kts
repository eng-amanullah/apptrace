pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "apptrace-android"

include(
    ":core:common",
    ":core:network",
    ":core:service",
    ":core:ui",
    ":domain",
    ":data",
    ":interfaces:classic",
    ":interfaces:classic:classic-inspector",
    ":interfaces:classic:classic-feed",
    ":interfaces:classic:classic-mock",
    ":interfaces:classic:classic-db",
    ":interfaces:classic:classic-curl",
    ":interfaces:classic:classic-settings",
    ":interfaces:classic:classic-detail",
    ":interfaces:classic:classic-logcat",
    ":interfaces:classic:classic-leaks",
    ":interfaces:classic:classic-profiler",
    ":interfaces:classic:classic-tools",
    ":interfaces:classic:classic-recomposition",
    ":interfaces:classic:classic-lifecycle",
    ":interfaces:simple",
    ":interfaces:simple:simple-common",
    ":interfaces:simple:simple-feed",
    ":interfaces:simple:simple-detail",
    ":interfaces:simple:simple-mock",
    ":interfaces:simple:simple-db",
    ":interfaces:simple:simple-curl",
    ":interfaces:simple:simple-logcat",
    ":interfaces:simple:simple-leaks",
    ":interfaces:simple:simple-profiler",
    ":interfaces:simple:simple-tools",
    ":interfaces:simple:simple-settings",
    ":apptrace",
    ":apptrace-no-op",
    ":compose-gradle-plugin",
    ":sample",
)

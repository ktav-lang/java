pluginManagement {
    repositories {
        gradlePluginPortal()
        // The foojay-resolver-convention plugin resolves its transitive
        // org.gradle.toolchains:foojay-resolver:0.9.0 -> gson dependency
        // through the plugin classpath, and plugins.gradle.org does not
        // host com.google.code.gson:gson. Serve exactly this artifact
        // from official Maven Central; versions are never changed here.
        exclusiveContent {
            filter {
                includeModule("com.google.code.gson", "gson")
            }
            forRepository {
                mavenCentral()
            }
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
}

rootProject.name = "ktav"

include("lib")
include("examples:basic")

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

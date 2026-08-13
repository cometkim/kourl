pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "kourl"

include(
    ":kourl-core",
    ":kourl-ktor",
    ":kourl-spring",
    ":kourl-android",
    ":kourl-ada",
)

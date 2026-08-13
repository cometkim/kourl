plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.vanniktech.maven.publish)
}

kotlin {
    explicitApi()

    jvmToolchain(17)

    jvm()

    js {
        nodejs()
    }

    // ktor-http publishes wasmJs but not wasmWasi.
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        nodejs()
    }

    // Native targets (must be a subset of kourl-core and ktor-http)
    linuxX64()
    linuxArm64()
    iosArm64()
    iosSimulatorArm64()
    macosArm64()
    mingwX64()

    sourceSets {
        commonMain.dependencies {
            api(project(":kourl-core"))
            api(libs.ktor.http)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

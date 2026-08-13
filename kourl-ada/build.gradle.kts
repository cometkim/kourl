plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.vanniktech.maven.publish)
}

kotlin {
    explicitApi()

    // linuxX64()
    // macosArm64()
    mingwX64()

    sourceSets {
        // The ada dependency keeps its whole API in platform source sets
        // (its published common metadata is empty), so the interop code
        // lives in mingwX64Main rather than commonMain.
        mingwX64Main.dependencies {
            api(project(":kourl-core"))
            api(libs.ada)
        }
        mingwX64Test.dependencies {
            implementation(kotlin("test"))
        }
    }
}

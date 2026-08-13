plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.vanniktech.maven.publish)
}

kotlin {
    explicitApi()
    jvmToolchain(17)
}

dependencies {
    api(project(":kourl-core"))

    // Stub-only android.jar published on Maven Central. It provides the
    // android.net.Uri signatures at compile time; at runtime the real
    // implementation comes from the Android platform. This keeps the module
    // a plain JAR — no AGP or Android SDK required to build or consume it.
    compileOnly(libs.android.stub)
}

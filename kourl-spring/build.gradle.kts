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
    api(libs.spring.web)

    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}

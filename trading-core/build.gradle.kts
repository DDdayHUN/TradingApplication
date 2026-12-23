plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.kotlin.jpa)
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)

    application
}

// Remove this if we switch to central repo management.
repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(libs.versions.java.get().toInt())
    compilerOptions {
        freeCompilerArgs.add("-Xjsr305=strict")
    }
}

dependencies {
    // CORE
    implementation(libs.bundles.coroutines)
    implementation(libs.gson)
    implementation(libs.bundles.jollyday)

    // IBKR
    implementation(files("libs/TwsApi.jar"))
    implementation(libs.protobuf.java)

    // SPRING
    implementation(libs.kotlin.reflect)
    implementation(libs.spring.boot.starter.oauth2.resource.server)
    implementation(libs.spring.boot.starter.web)
    implementation(libs.spring.boot.starter.data.jpa)
    implementation(libs.spring.boot.starter.validation)
    implementation(libs.spring.boot.starter.flyway)

    // DATABASE
    runtimeOnly(libs.postgresql)
    runtimeOnly(libs.flyway.database.postgresql)

    // TESTS
    testImplementation(platform(libs.junit.bom))
    testImplementation(platform(libs.testcontainers.bom))

    testImplementation(libs.spring.boot.starter.test)
    testImplementation(libs.spring.boot.starter.data.jpa.test)
    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.bundles.testcontainers)
    testImplementation(libs.mockito.kotlin)

    testRuntimeOnly(libs.junit.platform.launcher)
}

// Trading-core main
application { mainClass.set("tradingapp.core.MainKt") }

// Spring main
springBoot { mainClass.set("tradingapp.core.api.SpringMainKt") }

// Test
tasks.test {
    useJUnitPlatform()
    doFirst { // NOTE : Im not sure this is correct, so this is only temporary.
        val mockitoJar = configurations.testRuntimeClasspath.get()
            .files.firstOrNull { it.name.startsWith("mockito-core-") || it.name.startsWith("byte-buddy-agent-") }
        if (mockitoJar != null) {
            jvmArgs("-javaagent:${mockitoJar.absolutePath}")
        }
        jvmArgs("-Xshare:off")
    }
}

// Spring Boot executable JAR
tasks.bootJar {
    archiveFileName.set("tradingApp.jar")
    mainClass.set("tradingapp.core.api.SpringMainKt")
}

// Spring Boot local execution
tasks.bootRun {
    mainClass.set("tradingapp.core.api.SpringMainKt")
}
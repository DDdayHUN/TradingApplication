plugins {
    kotlin("jvm")
    kotlin("plugin.spring")
    kotlin("plugin.jpa")

    application

    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

group = "app.trading"
version = "1.0-SNAPSHOT"

repositories { mavenCentral() }
kotlin { jvmToolchain(21) }

// ====================================
// Versions
// ====================================

val protobufVersion = "4.31.1"
val gsonVersion = "2.13.2"
val coroutinesVersion = "1.10.2"
val junitVersion = "5.11.4"

dependencies {
    // ====================================
    // CORE
    // ====================================

    implementation(files("libs/TwsApi.jar"))
    implementation("com.google.protobuf:protobuf-java:$protobufVersion")
    implementation("com.google.code.gson:gson:$gsonVersion")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:$coroutinesVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-jdk8:$coroutinesVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-reactor:$coroutinesVersion")

    // ====================================
    // SPRING
    // ====================================

    implementation(kotlin("reflect"))
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-flyway")

    // ====================================
    // DATABASE
    // ====================================

    runtimeOnly("org.postgresql:postgresql")
    implementation("org.flywaydb:flyway-core")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")

    // ====================================
    // TESTS
    // ====================================

    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation(kotlin("test-junit5"))
    testImplementation(platform("org.junit:junit-bom:$junitVersion"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation(platform("org.testcontainers:testcontainers-bom:1.19.8"))
    testImplementation("org.testcontainers:junit-jupiter")
    testImplementation("org.testcontainers:postgresql")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.4.0")
}

// ====================================
// Trading-core MAIN
// ====================================

application { mainClass.set("MainKt") }

tasks.test { useJUnitPlatform() }

// ====================================
// Spring MAIN
// ====================================

springBoot { mainClass.set("api.SpringMainKt") }
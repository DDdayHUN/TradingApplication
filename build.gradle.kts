plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.kotlin.jpa) apply false
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.spring.dependency.management) apply false
}

allprojects {
    group = "app.trading"
    version = "1.0-SNAPSHOT"
}

//===========================================================//
// .env loading (tracked as a configuration-cache input)
//===========================================================//
val envVariables: Map<String, String> =
    providers.fileContents(layout.projectDirectory.file(".env"))
        .asText.orNull          // null when the file doesn't exist
        ?.lineSequence()
        ?.map { it.trim().removePrefix("export ").trim() }
        ?.filter { it.isNotEmpty() && !it.startsWith("#") && '=' in it }
        ?.associate { line ->
            val (key, value) = line.split("=", limit = 2)
            key.trim() to value.trim().removeSurrounding("\"").removeSurrounding("'")
        }
        .orEmpty()

subprojects {
    tasks.withType<JavaExec>().configureEach {
        environment(envVariables)
    }
}
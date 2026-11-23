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
// NOTE : This only reads the root '.env', if we ever want to merge all '.env' files into a single variable then we should do that differently.
val envVariables: Map<String, String> =
    providers.fileContents(layout.projectDirectory.file(".env"))
        .asText.orNull          // null when the file doesn't exist
        ?.lineSequence()
        ?.withIndex()
        ?.map { (i, raw) -> IndexedValue(i, raw.trim().removePrefix("export ").trim()) }
        ?.filter { (_, line) -> line.isNotEmpty() && !line.startsWith("#") && '=' in line }
        ?.fold(mutableMapOf<String, String>()) { acc, (i, line) ->
            val parts = line.split("=")
            if (parts.size != 2) throw GradleException("Invalid '.env' line: expected KEY=VALUE with exactly one '='.")
            val (keyPart, valuePart) = parts

            val key = keyPart.trim()
            if (key.isBlank()) throw GradleException("Invalid '.env' key, key is blank.")
            if (key in acc) throw GradleException("Duplicate key with name:{$key}.")

            val value = valuePart.trim().removeSurrounding("\"").removeSurrounding("'")
            if(value.isBlank()) throw GradleException("Invalid '.env' value, value is blank.")

            acc[key] = value
            acc
        }
        .orEmpty()

subprojects {
    tasks.withType<JavaExec>().configureEach {
        environment(envVariables)
    }
}
plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.spring.dependency.management) apply false
    alias(libs.plugins.kotlinter) apply false
    alias(libs.plugins.dependency.check)
}

allprojects {
    group = "com.wallet"
    version = "0.1.0-SNAPSHOT"

    repositories {
        mavenCentral()
    }
}

subprojects {
    apply(plugin = "org.jetbrains.kotlin.jvm")

    configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
        jvmToolchain(21)
    }

    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
        compilerOptions {
            allWarningsAsErrors.set(false)
            javaParameters.set(true)
        }
    }

    tasks.withType<Test> {
        useJUnitPlatform()
    }
}

fun resolveNvdApiKey(): String? =
    sequenceOf(
        System.getenv("NVD_API_KEY"),
        providers.gradleProperty("dependencyCheck.nvd.apiKey").orNull,
        layout.projectDirectory.file("gradle.properties.local").asFile
            .takeIf { it.isFile }
            ?.readLines()
            ?.firstOrNull { it.startsWith("dependencyCheck.nvd.apiKey=") }
            ?.substringAfter("=")
            ?.trim(),
    ).firstOrNull { !it.isNullOrBlank() }

dependencyCheck {
    formats.set(listOf("HTML", "JSON"))
    failBuildOnCVSS.set(7.0f)
    suppressionFile.set("gradle/dependency-check-suppressions.xml")
    nvd.apiKey.set(providers.provider { resolveNvdApiKey() })
    nvd.validForHours.set(168)
    nvd.delay.set(4000)
    analyzers.assemblyEnabled.set(false)
    data.directory.set("build/dependency-check-data")
}

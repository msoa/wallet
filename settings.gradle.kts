pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "wallet"

include(
    "domain",
    "validation",
    "core",
    "backend",
    "wallet-read",
    "wallet-write",
    "coverage",
)

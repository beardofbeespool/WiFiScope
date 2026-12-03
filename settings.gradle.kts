// settings.gradle.kts — tells Gradle WHERE to download plugins/libraries from,
// and WHICH modules make up this project (just one: ":app").
pluginManagement {
    repositories {
        google()            // Android Gradle Plugin + AndroidX libraries live here
        mavenCentral()      // Kotlin + most other open-source libraries
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Force every module to use the repositories declared here (keeps builds predictable).
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "WiFiScope"
include(":app")

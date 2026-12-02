pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Kadb's SPAKE2 implementation for wireless pairing is published here.
        maven("https://jitpack.io")
    }
}
rootProject.name = "CleanTV"
include(":app")
include(":home")

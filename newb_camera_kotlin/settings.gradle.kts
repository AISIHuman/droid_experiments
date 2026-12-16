// Where Gradle looks for plugins and libraries.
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
    }
}

rootProject.name = "newb_camera_kotlin"

// Two independent example apps. Neither depends on the other.
include(":camera2_basic")
include(":camerax_basic")

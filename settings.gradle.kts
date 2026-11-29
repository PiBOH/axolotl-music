@file:Suppress("UnstableApiUsage")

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
        maven { setUrl("https://jitpack.io") }
    }
}

rootProject.name = "axolotl-music"

// Axolotl Music DE: the desktop edition and the pure-JVM modules it
// compiles against.
include(":desktop")
include(":innertube")
include(":lyricsProvider")
include(":spotify")
include(":sync")


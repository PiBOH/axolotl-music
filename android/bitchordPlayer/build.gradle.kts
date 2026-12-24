import org.jetbrains.kotlin.gradle.dsl.JvmTarget

val innerTubeXVersion = providers.gradleProperty("innerTubeXVersion").get()

/*
 * BitChord's `sharedUi` module, imported verbatim as this app's Apple Music v17
 * player. The sources under `src/` are the reference's own (see
 * `README-IMPORT.md`): only this build file is ours, so the module compiles
 * against the Compose, Coil and Haze versions this app already resolves
 * instead of dragging a second Compose graph into the APK.
 *
 * The Android target is declared with AGP 9's multiplatform library plugin, as
 * this app's own `:shared` module is; `com.android.library` no longer applies
 * next to the Kotlin multiplatform plugin.
 */

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    android {
        namespace = "com.music.bitchord.sharedui"
        compileSdk {
            version = release(37) { minorApiLevel = 2 }
        }
        minSdk = 24
        androidResources.enable = true
        compilerOptions.jvmTarget.set(JvmTarget.JVM_21)
    }

    applyDefaultHierarchyTemplate()

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
        // The imported sources are the reference's, comments and all: their
        // warnings are not this build's to fix.
        suppressWarnings = true
    }

    sourceSets {
        // The player is written once against the JDK, as the reference writes
        // it, and the phone target draws that same code.
        val jvmSharedMain by creating {
            dependsOn(commonMain.get())
        }
        androidMain.get().dependsOn(jvmSharedMain)

        commonMain.dependencies {
            api("org.jetbrains.compose.runtime:runtime:${libs.versions.compose.get()}")
            api("org.jetbrains.compose.foundation:foundation:${libs.versions.compose.get()}")
            api("org.jetbrains.compose.animation:animation:${libs.versions.compose.get()}")
            api("org.jetbrains.compose.ui:ui:${libs.versions.compose.get()}")
            api("org.jetbrains.compose.material3:material3:${libs.versions.composeMaterial3.get()}")
            api("org.jetbrains.compose.material:material-icons-extended:1.7.3")
            api("org.jetbrains.compose.components:components-resources:${libs.versions.componentsResources.get()}")
            api("dev.chrisbanes.haze:haze:1.3.1")
            api("dev.chrisbanes.haze:haze-materials:1.3.1")
            api("io.coil-kt.coil3:coil-compose:${libs.versions.coil.get()}")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:${libs.versions.kotlinxSerialization.get()}")
        }
        jvmSharedMain.dependencies {
            implementation(libs.okhttp)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
            implementation("com.github.MetrolistGroup.innertubex:innertubex:$innerTubeXVersion")
            implementation("org.jsoup:jsoup:1.22.2")
            implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.26.3")
        }
        androidMain.dependencies {
            implementation("androidx.appcompat:appcompat:1.7.0")
            implementation("androidx.activity:activity-compose:1.9.3")
            implementation("androidx.core:core-ktx:1.15.0")
            implementation("androidx.palette:palette-ktx:1.0.0")
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.music.bitchord.sharedui.resources"
    generateResClass = always
}

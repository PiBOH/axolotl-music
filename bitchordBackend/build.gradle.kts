/*
 * BitChord v1.10.1 Hotfix backend (authorized exception in AGENTS.md):
 * the reference's shared data, network and playback core, imported for the
 * desktop backend. Packages and comments stay BitChord's; only this build
 * file is ours.
 */
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

val innerTubeXVersion = providers.gradleProperty("innerTubeXVersion").get()

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }
    jvmToolchain(25)
    sourceSets {
        getByName("jvmMain") {
            dependencies {
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.okhttp)
                implementation(libs.ktor.client.websockets)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.serialization.json)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.okhttp)
                implementation("org.jsoup:jsoup:1.22.2")
                implementation("com.github.MetrolistGroup.innertubex:innertubex:$innerTubeXVersion")
                implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.26.3")
                compileOnly("com.microsoft.onnxruntime:onnxruntime:1.20.0")
            }
        }
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions.suppressWarnings.set(true)
}

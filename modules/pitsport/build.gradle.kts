import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
            freeCompilerArgs.add("-Xexpect-actual-classes")
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
            freeCompilerArgs.add("-Xexpect-actual-classes")
        }
    }

    sourceSets {
        commonMain.dependencies {
            compileOnly(project(":module-api"))
            compileOnly(compose.runtime)
            compileOnly(compose.foundation)
            compileOnly(compose.material3)
            compileOnly(compose.materialIconsExtended)
            compileOnly(compose.ui)
            compileOnly(libs.kotlinx.coroutines.core)
            compileOnly(libs.kotlinx.serialization.json)
            compileOnly(libs.ktor.client.core)
            compileOnly(libs.ktor.client.content.negotiation)
            compileOnly(libs.ktor.serialization.kotlinx.json)
        }

        androidMain.dependencies {
            compileOnly(libs.ktor.client.okhttp)
            compileOnly(libs.androidx.media3.exoplayer)
            compileOnly(libs.androidx.media3.exoplayer.hls)
            compileOnly(libs.androidx.media3.ui)
        }

        val desktopMain by getting {
            dependencies {
                compileOnly(project(":module-api"))
                compileOnly(compose.runtime)
                compileOnly(compose.foundation)
                compileOnly(compose.material3)
                compileOnly(compose.materialIconsExtended)
                compileOnly(compose.ui)
                compileOnly(libs.kotlinx.coroutines.core)
                compileOnly(libs.ktor.client.cio)
            }
        }
    }
}

android {
    namespace = "com.coffee.modules.pitsport"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

apply(from = rootProject.file("gradle/coffee-module-export.gradle"))
apply(from = rootProject.file("gradle/coffee-module-export-jvm.gradle"))

(extra["registerCoffeeModuleExport"] as groovy.lang.Closure<*>).call(
    "pitsport",
    "com.coffee.modules.pitsport.PitSportModule",
    mapOf(
        "title" to "SportsStream",
        "tagline" to "Live sports streams and motorsport",
        "accent" to "TERRACOTTA",
        "version" to "1.1.0",
    ),
)

(extra["registerCoffeeModuleJvmExport"] as groovy.lang.Closure<*>).call(
    "pitsport",
    "com.coffee.modules.pitsport.StreamedDesktopModule",
    mapOf(
        "title" to "SportsStream",
        "tagline" to "Live sports streams and motorsport",
        "accent" to "TERRACOTTA",
        "version" to "1.1.0",
    ),
)

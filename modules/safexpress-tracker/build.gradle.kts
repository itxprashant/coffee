import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.coffee.modules.safexpress"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    compileOnly(project(":module-api"))
    compileOnly(libs.kotlinx.coroutines.core)
    compileOnly(libs.kotlinx.serialization.json)
    compileOnly(libs.ktor.client.core)
    compileOnly(libs.ktor.client.okhttp)
    compileOnly(libs.ktor.client.content.negotiation)
    compileOnly(libs.ktor.serialization.kotlinx.json)

    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    compileOnly(composeBom)
    compileOnly("androidx.compose.ui:ui")
    compileOnly("androidx.compose.foundation:foundation")
    compileOnly("androidx.compose.material3:material3")
    compileOnly("androidx.compose.material:material-icons-extended")
}

apply(from = rootProject.file("gradle/coffee-module-export.gradle"))

(extra["registerCoffeeModuleExport"] as groovy.lang.Closure<*>).call(
    "safexpress-tracker",
    "com.coffee.modules.safexpress.SafexpressModule",
    mapOf(
        "title" to "Safexpress",
        "tagline" to "Track your courier shipment",
        "accent" to "SAGE",
    ),
)

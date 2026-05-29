import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.intellij.platform")
    id("org.jetbrains.changelog")
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21"
}

dependencies {
    testImplementation("junit:junit:4.13.2")

    // Jetpack Compose Multiplatform for desktop - provides org.jetbrains.compose packages
    implementation("org.jetbrains.compose.runtime:runtime:1.6.2")
    implementation("org.jetbrains.compose.foundation:foundation:1.6.2")
    implementation("org.jetbrains.compose.ui:ui:1.11.0")

    // IntelliJ Platform Gradle Plugin Dependencies Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html
    intellijPlatform {
        intellijIdea("2025.2.6.2")
        bundledPlugin("com.intellij.modules.platform")
        bundledPlugin("com.intellij.java")
        bundledPlugin("com.intellij.gradle")
        bundledModule("intellij.platform.jewel.foundation")
        bundledModule("intellij.platform.jewel.ui")
        bundledLibrary("intellij.libraries.compose.runtime")
        bundledLibrary("intellij.libraries.compose.foundation.desktop")
        bundledLibrary("intellij.libraries.skiko")
        bundledModule("intellij.platform.jewel.ideLafBridge")
        testFramework(TestFrameworkType.Platform)
    }
}

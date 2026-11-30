buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // AGP 9 carries a built-in Kotlin plugin (2.2.10). Pin the Kotlin Gradle
        // plugin to the release this project actually targets, otherwise the
        // built-in Kotlin support and the Compose compiler plugin would resolve
        // to two different Kotlin versions.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

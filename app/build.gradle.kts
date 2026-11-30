import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.bugenzhao.mnga"
    // COUI 0.0.1-alpha17 requires compileSdk 37 with minor API level 1, and
    // declares AGP 9.1.0 as its floor.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    // Release signing credentials. The keystore and passwords live in
    // app/release-keystore.properties, which is git-ignored; a backup copy is
    // kept under ~/Documents/LumaGA-release-signing/. Without the properties
    // file the release build falls back to the debug key so a self-built APK is
    // still installable.
    val releaseKeystorePropertiesFile = rootProject.file("app/release-keystore.properties")
    val releaseKeystoreProperties = Properties().apply {
        if (releaseKeystorePropertiesFile.exists()) {
            releaseKeystorePropertiesFile.inputStream().use { load(it) }
        }
    }

    defaultConfig {
        applicationId = "com.bugenzhao.mnga"
        minSdk = 36
        targetSdk = 37
        versionCode = 10123
        // 带后缀便于一眼区分是自编的 COUI 版本，而不是商店/官方原版
        versionName = "1.1.23-coui"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // 腾讯 Bugly 崩溃监控。AppID 通过 gradle 属性注入（本地
        // gradle.properties 或 CI secrets），未配置时监控不启用。
        val buglyAppId = (project.findProperty("buglyAppId") as? String).orEmpty()
        buildConfigField("String", "BUGLY_APP_ID", "\"$buglyAppId\"")
        buildConfigField("boolean", "BUGLY_ENABLED", "${buglyAppId.isNotEmpty()}")

        // The Rust logic backend ships prebuilt .so files for three ABIs. Only
        // the arm64 slice is needed on a real device; dropping the emulator
        // slices removes ~33 MB from the APK.
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    signingConfigs {
        // Checked-in debug keystore (standard debug credentials) so that
        // self-built APKs install over each other.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        // Release signing (credentials from app/release-keystore.properties).
        create("release") {
            if (releaseKeystorePropertiesFile.exists()) {
                storeFile = file(releaseKeystoreProperties["storeFile"] as String)
                storePassword = releaseKeystoreProperties["storePassword"] as String
                keyAlias = releaseKeystoreProperties["keyAlias"] as String
                keyPassword = releaseKeystoreProperties["keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            // R8 代码压缩 + 资源压缩：编译已搬到 GitHub Actions（90 分钟超时 +
            // Gradle 缓存），本地编译慢不再是理由。JNI 桥接 / protobuf / Bugly /
            // Coil 的 keep 规则均已就位（app/proguard-rules.pro 与 logic/consumer-rules.pro），
            // 实测可将 APK 从 ~37 MB 降到 ~25 MB。
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (releaseKeystorePropertiesFile.exists()) {
                signingConfigs.getByName("release")
            } else {
                // Self-use builds have no release key on disk; debug signing
                // keeps the output installable.
                signingConfigs.getByName("debug")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // AGP 9 默认不再压缩 dex（useLegacyPackaging 默认 false），55 MB 的
        // dex 会原样 STORED 进 APK，导致包体从 36 MB 涨到 77 MB。
        // 重新开启压缩后 dex 会压到约 15 MB，APK 回到 36 MB 左右。
        dex {
            useLegacyPackaging = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":logic"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.bugly.crashreport)
    implementation(libs.bugly.nativecrashreport)
    implementation(libs.kotlinx.coroutines.android)

    // COUI (ColorOS 17「凝光视效」) components, plus the Material 3 bridge so
    // the Material components we keep (Text, Icon, LazyColumn, ...) inherit the
    // COUI color scheme instead of the M3 baseline.
    implementation(libs.coui)
    implementation(libs.coui.material3)
    implementation(libs.coui.icons)

    debugImplementation(libs.androidx.compose.ui.tooling)

    // Instrumented tests (currently not run in CI; the emulator workflow was
    // removed because software-rendered emulators couldn't finish in time).
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test:runner:1.6.1")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")

    // Local JVM unit tests (no Android framework needed).
    testImplementation("junit:junit:4.13.2")
}

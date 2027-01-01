plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.fortune.stall"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.fortune.stall"
        minSdk = 24
        targetSdk = 37
        versionCode = 3
        versionName = "1.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // GitHub Actions 自动构建签名：复用历史 debug 证书，保证与既有安装包同签名、可覆盖安装
    signingConfigs {
        create("release") {
            storeFile = file("wenxin.jks")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        // 对调试包也开启 R8 压缩：移除未使用的 Compose / 库代码，显著减小 APK
        debug {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // 本地发行包跳过 lint 致命检查（图标别名告警不影响运行）
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    // 极简打包：排除运行时不使用的构建元数据与 kotlin 反射内置信息
    packagingOptions {
        resources {
            excludes += listOf(
                "assets/dexopt/baseline.prof",
                "assets/dexopt/baseline.profm",
                "DebugProbesKt.bin",
                "kotlin/**",
                "META-INF/*.version",
                "META-INF/version-control-info.textproto",
                "META-INF/com/android/build/gradle/app-metadata.properties"
            )
        }
    }
}

// compileSdk/targetSdk = 37（Android 17）、minSdk = 24（Android 7.0）。
// 固定 core 版本，避免传递依赖把 core 拉到要求更高 compileSdk 的版本。
configurations.all {
    resolutionStrategy {
        force("androidx.core:core:1.16.0")
        force("androidx.core:core-ktx:1.16.0")
    }
}

dependencies {
    implementation("androidx.core:core:1.16.0")
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.foundation.layout)
    // material3 已移除：少量标准控件由 ui/components/MaterialLite.kt 基于 foundation 实现
}

// Compose 1.6.8 中部分 Foundation / Layout API 仍标记实验性，统一 opt-in
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions.freeCompilerArgs.addAll(
        "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
        "-opt-in=androidx.compose.foundation.layout.ExperimentalLayoutApi"
    )
}

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// 预览端的页面 (组件, 令牌, 动效), 只用库里的件拼。安卓壳在 :preview, 桌面截图在 :gallery:previewShots, 两端画同一份。
val desktopOnly = providers.gradleProperty("desktopOnly").orNull == "true"

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.library) apply false
}

if (!desktopOnly) apply(plugin = "com.android.library")

kotlin {
    jvmToolchain(17)
    jvm("desktop")
    if (!desktopOnly) {
        androidTarget { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":hx-ui-kt"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
        }
    }
}

if (!desktopOnly) {
    extensions.configure<com.android.build.api.dsl.LibraryExtension>("android") {
        namespace = "com.hengxin.hxui.preview.ui"
        compileSdk = 37
        defaultConfig { minSdk = 26 }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
    }
}

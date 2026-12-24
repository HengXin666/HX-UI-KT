import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// HX-UI-KT: HX-UI 的 Compose Multiplatform 实现 (安卓 + 桌面)。令牌, 动效, 与业务无关的基础件和图表。
val desktopOnly = providers.gradleProperty("desktopOnly").orNull == "true"

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.library) apply false
    `maven-publish`
}

if (!desktopOnly) apply(plugin = "com.android.library")

group = providers.gradleProperty("GROUP").get()
version = providers.gradleProperty("VERSION_NAME").get()

kotlin {
    jvmToolchain(17)
    jvm("desktop")
    if (!desktopOnly) {
        androidTarget {
            compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
            publishLibraryVariants("release")
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            implementation(compose.components.resources)
            api(libs.haze)
            api(libs.haze.blur)
            // 壁纸取色: Material Color Utilities 的 Kotlin 多平台版
            implementation(libs.materialkolor.mcu)
        }
        commonTest.dependencies { implementation(kotlin("test")) }
        // 权限管理 (#7) 的安卓实现: 申请窗, 状态查询, 回前台重查
        if (!desktopOnly) {
            androidMain.dependencies {
                implementation(libs.androidx.activity.compose)
                implementation(libs.androidx.core.ktx)
                implementation(libs.androidx.lifecycle.runtime.compose)
            }
        }
    }
}

// 自带字体 (Inter 子集) 走 Compose 资源, 两端同一份文件
compose.resources {
    packageOfResClass = "com.hengxin.hxui.res"
    publicResClass = false
}

if (!desktopOnly) {
    extensions.configure<com.android.build.api.dsl.LibraryExtension>("android") {
        namespace = "com.hengxin.hxui"
        compileSdk = 37
        defaultConfig { minSdk = 26 }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
    }
}

publishing {
    publications.withType<MavenPublication>().configureEach {
        pom {
            name.set("HX-UI-KT")
            description.set("HX-UI for Compose Multiplatform (Android + Desktop)")
            url.set("https://github.com/HengXin666/HX-UI-KT")
            licenses {
                license {
                    name.set("Apache-2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                }
            }
            scm { url.set("https://github.com/HengXin666/HX-UI-KT") }
        }
    }
    // 发布到本地目录, CI 把它并进 gh-pages 的 maven/
    repositories {
        maven {
            name = "pages"
            url = uri(rootProject.layout.buildDirectory.dir("maven"))
        }
    }
}

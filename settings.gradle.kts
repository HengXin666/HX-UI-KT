pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "HX-UI-KT"

// -PdesktopOnly=true: 只构建桌面目标和画廊, 不需要安卓 SDK
val desktopOnly = providers.gradleProperty("desktopOnly").orNull == "true"
include(":hx-ui-kt", ":preview-ui", ":gallery")
// 安卓预览端 (可安装的 app), 要安卓 SDK
if (!desktopOnly) include(":preview")

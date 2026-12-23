// 空白使用方工程: 只配公开的 Pages 仓库 (不配任何令牌), 证明发布的版本能被解析并编译
pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven(providers.gradleProperty("hxRepo").orElse("https://hengxin666.github.io/HX-UI-KT/maven").get())
    }
}
rootProject.name = "consumer-smoke"

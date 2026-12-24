plugins {
    kotlin("jvm") version "2.4.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21"
    id("org.jetbrains.compose") version "1.12.2"
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation("io.github.hengxin666:hx-ui-kt:${providers.gradleProperty("hxVersion").orElse("0.3.0").get()}")
    implementation(compose.desktop.currentOs)
}

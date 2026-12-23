// 桌面组件画廊: ./gradlew :gallery:run -PdesktopOnly=true; 无界面截图 :gallery:screenshots
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":hx-ui-kt"))
    implementation(compose.desktop.currentOs)
}

compose.desktop {
    application { mainClass = "com.hengxin.hxui.gallery.MainKt" }
}

// 输出 gallery/build/screenshots/{dark,light,hxkt-indigo,hxkt-ink}.png
tasks.register<JavaExec>("screenshots") {
    group = "verification"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.hengxin.hxui.gallery.ShotKt")
    args(layout.buildDirectory.dir("screenshots").get().asFile.path)
    systemProperty("java.awt.headless", "true")
    maxHeapSize = "1g"
}

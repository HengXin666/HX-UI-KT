// 桌面组件画廊: ./gradlew :gallery:run -PdesktopOnly=true; 无界面截图 :gallery:screenshots
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":hx-ui-kt"))
    implementation(project(":preview-ui"))
    implementation(compose.desktop.currentOs)
}

compose.desktop {
    application { mainClass = "com.hengxin.hxui.gallery.MainKt" }
}

// 输出 gallery/build/screenshots/{dark,light,hxkt-indigo,hxkt-ink,seed-dark,seed-light,seed-nord}.png
tasks.register<JavaExec>("screenshots") {
    group = "verification"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.hengxin.hxui.gallery.ShotKt")
    args(layout.buildDirectory.dir("screenshots").get().asFile.path)
    systemProperty("java.awt.headless", "true")
    maxHeapSize = "1g"
}

// 安卓预览端各页的手机尺寸截图 (同一份 :preview-ui 代码在桌面画): gallery/build/preview-shots/*.png
tasks.register<JavaExec>("previewShots") {
    group = "verification"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.hengxin.hxui.gallery.PreviewShotKt")
    // -PshotOnly=home,chat 只出这几屏
    args(listOfNotNull(layout.buildDirectory.dir("preview-shots").get().asFile.path, providers.gradleProperty("shotOnly").orNull))
    environment("FONTCONFIG_FILE", file("fontconfig/fonts.conf").absolutePath)
    systemProperty("java.awt.headless", "true")
    maxHeapSize = "1g"
}

// 聊天与协作 7 屏 x 静 深浅, 与新稿同尺寸 (390x844dp, 2x): gallery/build/chat-shots/*.png
tasks.register<JavaExec>("chatShots") {
    group = "verification"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.hengxin.hxui.gallery.ChatShotKt")
    // -PchatOnly=Room,Topic 只出这几屏
    args(listOfNotNull(layout.buildDirectory.dir("chat-shots").get().asFile.path, providers.gradleProperty("chatOnly").orNull))
    environment("FONTCONFIG_FILE", file("fontconfig/fonts.conf").absolutePath)
    systemProperty("java.awt.headless", "true")
    maxHeapSize = "1g"
}

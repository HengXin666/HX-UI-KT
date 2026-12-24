// HX-UI-KT 安卓预览端: 装到手机上点开看组件, 令牌, 动效。页面在 :preview-ui, 这里只是安卓壳。
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

kotlin { jvmToolchain(17) }

android {
    namespace = "com.hengxin.hxui.preview.app"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.hengxin.hxui.preview"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = providers.gradleProperty("VERSION_NAME").get()
    }
    buildTypes {
        // 预览包不上架: release 也用调试签名, 拿到就能装
        release {
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":preview-ui"))
    // 通知: 壳要读点击带回来的路由 (hxNotifyRoute) 和在 CI 实测里直接发样张
    implementation(project(":hx-ui-kt"))
    implementation(libs.androidx.activity.compose)
}

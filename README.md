# HX-UI-KT

[HX-UI](https://github.com/HengXin666/HX-UI) 的 Compose Multiplatform 实现 (安卓 + 桌面): 令牌, 动效 (`HxMotion`), 与业务无关的基础件和图表。包名 `com.hengxin.hxui`, 主题入口 `HxTheme`。令牌只认锁定的 HX-UI 2.27.0 (`tokens/`)。

## 引用

不用令牌, 加一个 Maven 仓库即可:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://hengxin666.github.io/HX-UI-KT/maven")
    }
}

// build.gradle.kts (KMP 的 commonMain, 或安卓 / 桌面模块)
dependencies {
    implementation("io.github.hengxin666:hx-ui-kt:0.1.0")
}
```

```kotlin
HxTheme(Appearance(dark = true)) { HxButton("OK", onClick = {}) }
// 使用方自己的皮肤经 overrides 注入, 不进库
HxTheme(appearance, overrides = HxSkin(myLight, myDark)) { ... }
```

本地联调 (改库的同时看使用方): 在使用方的 `settings.gradle.kts` 里 `includeBuild("../HX-UI-KT")`, Gradle 用本地源码替换 `io.github.hengxin666:hx-ui-kt`, 不用子模块。

## 仓库

| 目录 | 内容 |
|---|---|
| `hx-ui-kt/` | 库 (KMP: `androidTarget` + `jvm("desktop")`) |
| `preview-ui/` `preview/` | 安卓预览端: 组件, 令牌, 动效都能点开体验。`./gradlew :preview:assembleRelease` 出可安装包; 各页截图 `:gallery:previewShots` (桌面按手机尺寸画同一份页面) |
| `gallery/` | 桌面画廊: `./gradlew :gallery:run -PdesktopOnly=true`; 截图 `:gallery:screenshots` |
| `tokens/` | 锁定版本的 HX-UI 令牌副本 (`hx-ui.lock.json` + `hx-ui-2.27.0/`) |
| `tools/` | `gen-tokens.mjs` (由令牌副本生成 `HxUiTokens.kt` `HxVariants.kt`, `--check` 核对), `check-boundary.mjs` (库不引用使用方代码) |
| `docs/` | 视觉与动效规范 `hx-ui-kt.md`, 发布 `publishing.md` |

## 构建

```sh
./gradlew -PdesktopOnly=true :hx-ui-kt:compileKotlinDesktop :gallery:screenshots   # 不需要安卓 SDK
./gradlew :hx-ui-kt:assemble                                                       # 含安卓
```

## 许可

Apache-2.0。自带字体 Inter 子集按 SIL OFL 1.1 (`hx-ui-kt/src/commonMain/composeResources/files/INTER-OFL.txt`)。

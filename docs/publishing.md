# 发布

Maven 仓库是本仓 `gh-pages` 分支的 `maven/`, 即 https://hengxin666.github.io/HX-UI-KT/maven 。坐标 `io.github.hengxin666:hx-ui-kt` (Gradle 模块元数据, 安卓 / 桌面各一个变体 `hx-ui-kt-android` `hx-ui-kt-desktop`)。

1. 改 `gradle.properties` 的 `VERSION_NAME`, 合进 main
2. 打 tag `vX.Y.Z` 推上去, `publish` 工作流在 CI 里构建并 `publishAllPublicationsToPagesRepository`, 把 `build/maven` 并进 `gh-pages/maven/` 提交
3. 工作流最后用一个空白 Gradle 工程 (`tools/consumer-smoke/`) 只配这个仓库地址, 解析并编译引用新版本

已发布的版本不覆盖: 同版本目录已存在时工作流失败。

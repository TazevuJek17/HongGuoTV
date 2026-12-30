## 红果Go 2.2.2-phone.46

- 从搜索和历史记录等列表进入详情后，返回时保留原来的页面和浏览位置。跨季播放后返回，会打开当前播放季的详情。
- 搜索支持键盘直接提交和加载失败重试。修改关键词后清除旧结果，翻页自动去重。
- 详情页与「接着看」使用相同的续播规则。选集时可查看已看集数的进度，待上线作品和加载失败分开提示。
- 切到后台后，缓冲完成也不会突然出声。手动暂停后回到前台会保持暂停。
- 修复快速取消请求可能导致后续加载卡住的问题，改善首次启动错误提示和旧版 Android 导航栏兼容性。

## 安装与升级

43 至 45 版可在「我的 → 设置 → 关于」点击「检查更新」。42 版及更早版本请手动覆盖安装一次，无需卸载。

手动安装请下载 **红果Go.apk**（浏览器可能保存为 Go.apk）。如需保留中文文件名，可下载 **红果Go.zip**，解压后安装。无需单独下载 update.json。

应用更新来自 [TazevuJek17/HongGuoTV](https://github.com/TazevuJek17/HongGuoTV)，数据接口仍由 HongGuoAPI 提供。

包名为 `com.x.hongguotv.review`，versionCode 为 `2026121346`，minSdk=`23`。支持 arm64-v8a 和 armeabi-v7a，沿用 45 版签名。

基于 [xycvip/HongGuoTV](https://github.com/xycvip/HongGuoTV) 二次开发，沿用 GPL-3.0 许可。

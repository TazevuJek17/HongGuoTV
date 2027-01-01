# 红果Go

基于 [xycvip/HongGuoTV](https://github.com/xycvip/HongGuoTV) 的 Android 手机适配二创。保留原项目的横屏 TV 播放界面，主要完善手机触摸操作与竖屏观看体验。

应用显示名改为 **红果Go**，本仓库维护手机适配版本。

## 下载

- [下载红果Go 2.2.2-phone.48](https://github.com/TazevuJek17/HongGuoTV/releases/tag/phone-v2.2.2-48)
- [红果Go 宣传片](https://github.com/TazevuJek17/HongGuoTV/releases/download/phone-v2.2.2-37/HongGuoGo-promo.mp4)
- [所有发布版本](https://github.com/TazevuJek17/HongGuoTV/releases)

当前安装包的包名为 `com.x.hongguotv.review`，versionCode 为 `2026121348`。沿用此前手机适配版的调试证书，可覆盖安装同签名适配版，也可与上游原版并行安装。

## 手机适配内容

- 手机底部导航、追剧编辑入口和手机号登录入口。
- 横版、竖版视频分别布局，减少竖版画面上的控件遮挡。
- 横屏全屏保留 TV 播放界面，支持返回竖屏及左右滑动调整进度。
- 手机弹幕设置支持字号、不透明度、速度和显示区域调整。
- 播放进度条使用较小的可见滑块，同时保留触摸操作空间。

### 48 版更新

- 长按画面左侧或右侧，下滑并松手锁定倍速。锁定后，竖屏从两侧直接上滑解锁，中间上滑仍可切集。横屏全屏可在画面任意位置上滑解锁。
- 看到「松手解锁」后松手，恢复锁定前的倍速。松手前滑回原处可以取消。也可以打开倍速面板，点「解锁并恢复」。
- 锁定提示消失、同剧切集、转屏或重进播放器后仍可解锁。手动选择的 2× 和 3× 不会被上滑手势重置。

43 至 47 版可在「我的 → 设置 → 关于」点击「检查更新」。第 47 版已锁定的倍速需要手动选回常用速度一次。详见 [48 版更新说明](release-notes/phone.48.md)。

### 47 版更新

- 竖屏、横屏全屏和设置页统一提供 0.5× 到 3× 共 8 档倍速。每部剧可以单独设置，切集、转屏或重新打开后继续沿用。
- 长按画面左侧或右侧临时加速到 2×，按住上滑切到 3×。直接松手恢复原速，向下滑动后松手锁定，3 秒内可撤销。
- 竖屏从底部选择倍速，横屏从右侧选择。面板避开系统栏和挖孔，窄屏大字号可滚动。全屏进度条跟随实际倍速。

43 至 46 版可在「我的 → 设置 → 关于」点击「检查更新」。详见 [47 版更新说明](release-notes/phone.47.md)。

### 46 版更新

- 从搜索或历史记录打开详情，返回时保留原来的浏览位置。跨季播放后返回当前季的详情页。
- 搜索支持键盘提交和失败重试，翻页时自动去重。详情页与「接着看」使用同一条续播记录，选集时可查看已看进度。
- 修复快速切剧时可能出现的加载卡顿，以及切到后台后视频突然出声的问题。

43 至 45 版可在「我的 → 设置 → 关于」点击「检查更新」。详见 [46 版更新说明](release-notes/phone.46.md)。

### 45 版更新

在「我的 → 设置 → 关于」开启 **后台更新提醒** 并允许系统通知。开启后 Android 会在联网时约每 6 小时检查一次 GitHub Release，省电策略可能延迟检查。点击通知查看说明，再决定是否下载和安装。默认关闭，手动检查不受影响。

已安装 43、44 版可以直接点「检查更新」。42 版及更早版本请手动覆盖安装一次。详见 [45 版更新说明](release-notes/phone.45.md)。

### 44 版更新

- 详情页新增「系列」栏，有分季信息的剧可以直接切换到其他季。
- 详情页、竖屏播放和横屏全屏都支持连续滑动选集。点击分段可以快速定位，滑动时分段高亮同步变化。
- 安装包更新仅检查本仓库。**42 版及更早版本请手动下载覆盖安装一次，无需卸载。**

详见 [44 版更新说明](release-notes/phone.44.md)。

### 42 版更新

- 统一手机端黑白灰配色，修复详情页底色不一致和选集末行截断。
- 首页推荐支持左右滑动、首尾循环和自动轮播。
- 选集根据剧集总数自动分段，支持输入集号跳转和定位当前集。1000 集的剧分为 5 段。

详见 [42 版更新说明](release-notes/phone.42.md)。

### 37 版更新

应用统一更名为红果Go，保留原包名、签名和播放功能。已在模拟器上验证从 36 版覆盖安装。详见 [37 版更新说明](release-notes/phone.37.md)。

### 36 版修复

- 暂停后的播放图标、缓冲指示和拖动提示按实际视频区域居中。
- 拖动进度显示目标时间，拖动期间控制条保持可见。
- 修复横版视频选集面板不显示。
- 播放失败显示错误说明与重试入口。
- 弹幕设置固定标题与“完成”按钮，修正手机全屏设置字号。
- 演员榜手机版提示改为手势说明。

详细记录见 [36 版更新说明](release-notes/phone.36.md)。

## 本地构建

环境：JDK 17、Android SDK 36；源码目录：`kotlin-tv`。项目包含 Gradle Wrapper。

Windows PowerShell 构建调试包：

```powershell
cd kotlin-tv
$env:HONGGUOTV_APPLICATION_ID = "com.x.hongguotv.review"
$env:HONGGUOTV_APP_LABEL = "红果Go"
$env:HONGGUOTV_VERSION_NAME = "2.2.2-phone.48"
$env:HONGGUOTV_VERSION_CODE = "2026121348"
.\gradlew.bat :app:assembleDebug
```

调试包输出：`kotlin-tv/app/build/outputs/apk/debug/app-debug.apk`。本机自动生成的调试证书通常与本仓库已发布 APK 的签名不同。

Release 构建需要自行配置 `HONGGUOTV_KEYSTORE`、`HONGGUOTV_STORE_PASSWORD`、`HONGGUOTV_KEY_ALIAS`、`HONGGUOTV_KEY_PASSWORD`，然后运行 `.\gradlew.bat :app:assembleRelease`。不要提交签名密钥或本机 `local.properties`。

默认仅打包 ARM 架构。x86 模拟器可设置 `HONGGUOTV_ABIS=armeabi-v7a,arm64-v8a,x86,x86_64` 后重新构建。

## 手机版更新通道

从 43 版起，应用仅检查本仓库的最新正式 Release。42 版及更早版本需要手动覆盖安装一次。数据脚本仍由上游 HongGuoAPI 提供。

发布时请沿用 [48 版说明模板](release-notes/phone.48.md)，保留包名、versionCode 和 minSdk 的反引号格式，并填入 APK 的实际值。标签格式为 `phone-v2.2.2-48`，对应版本名 `2.2.2-phone.48`。将 APK 作为 `Go.apk` 附件上传，显示名称用 `红果Go.apk`。更新器使用 GitHub 提供的 SHA-256，安装前还会核对包名、版本和签名。请勿将其他渠道的版本标为 Latest。

从 45 版开始，连接 GitHub API 失败时会读取最新 Release 的 `update.json`。在仓库根目录执行以下命令，使用实际 APK 和同次构建的元数据生成该文件，将它与 APK 一起作为发布附件上传。

```powershell
python release-notes/build-phone-update.py 红果Go.apk kotlin-tv/app/build/outputs/apk/release/output-metadata.json
```

## 检查记录与反馈

48 版通过 274 项自动测试，覆盖锁定提示消失后上滑解锁、滑回取消、切集、横滑调进度和重新打开后的倍速恢复。按 1156 × 2510 屏幕尺寸和系统安全区测试了手势及提示位置，尚未在实体手机上实测。

47 版通过 260 项自动测试。手机布局按 1156 × 2510 截图尺寸、窄屏、大字号和横屏安全区进行控件渲染检查，尚未在实体手机上实测。

46 版通过 234 项自动测试。已在 Android 15 模拟器上从 45 版覆盖升级，验证搜索返回、跨分段选集、横屏返回竖屏和续播。

45 版通过 46 项自动测试，覆盖更新通道、后台任务、通知权限和同版本去重。

44 版通过 42 项自动测试，已在模拟器上验证从 43 版覆盖升级、跨季切换和连续选集。不同手机的显示效果可能略有差异。

反馈问题请附上手机型号、Android 版本、应用版本、视频横竖类型及复现步骤；布局问题可附截图。

## 来源与许可

原项目：[xycvip/HongGuoTV](https://github.com/xycvip/HongGuoTV)。感谢原作者及贡献者。

本项目保留上游版权声明，沿用 [GPL-3.0 许可证](LICENSE)。上游项目的原始说明保存在 [README.upstream.md](README.upstream.md)；其中下载入口和版本信息属于上游项目。

# Privacy Policy / 隐私政策 — SlideSpace 空间课件

- Publisher / 发布者: Boulea7 (GitHub author)
- Source repository / 源码仓库: <https://github.com/Boulea7/slidespace-xr>
- Privacy policy URL / 隐私政策网址: <https://github.com/Boulea7/slidespace-xr/blob/main/PRIVACY.md>
- Contact / 反馈与联系: GitHub Issues <https://github.com/Boulea7/slidespace-xr/issues>
- License / 许可: MIT

This policy describes the data handling of the SlideSpace Android application
(package `io.github.boulea7.slidespace`, launcher label **空间课件 SlideSpace**).

## 中文

空间课件 SlideSpace 是完全离线、MIT 开源的 PICO 空间课件播放器：

- 应用**不声明网络权限（无 `INTERNET`）**，Manifest 中**没有任何运行时权限声明**；
  不申请存储、相机、麦克风、眼动或手势追踪权限。系统文件选择器（SAF）与分享入口
  是系统提供的只读授权，应用不扫描全盘。
- 应用**没有账号、登录、云同步、在线分享、统计分析、广告或崩溃上报 SDK**，
  不收集、不上传课件内容与演讲数据；应用运行不需要网络连接，飞行模式下可完成
  打开课件、翻页、备注、计时与激光/聚光灯演示的完整流程。
- 经系统文件选择器或分享（VIEW/SEND）打开的 PDF（P0 仅 `application/pdf`）会被
  **复制**到应用私有目录 `filesDir/slidespace/decks/`，规范副本以课件内容的
  SHA-256 命名（`<sha256>.pdf`）。同一字节内容重复导入命中同一副本。
- 演讲备注、书签、续播位置与逐页停留统计仅以课件内容的 SHA-256 为键，保存在
  `filesDir/slidespace/` 下的 `notes/`、`bookmarks/`、`resume/`、`dwell/` JSON
  文件中；写入采用临时文件 + fsync + 原子重命名，并保留 `.bak` 备份；主文件损坏时
  自动回退备份，主备皆坏时隔离为 `.corrupt-<epoch>` 并以空数据启动，不会崩溃。
- 应用**不会修改或删除你设备上的原始文件**；删除单个课件只删除应用内副本及其
  关联数据。可在「设置 → 清除全部数据」删除 `filesDir/slidespace/` 下的全部
  课件副本与 JSON，或直接卸载应用；`android:allowBackup="false"`，数据不进入
  系统云备份。
- 应用内不打包第三方课件、字体或素材；原创样片由代码在本机生成。PICO Spatial
  SDK 为构建期依赖的专有平台 SDK，其运行时数据处理遵循 PICO 平台条款；本应用
  自身不向任何第三方发送数据。

如对隐私有任何疑问，欢迎通过 GitHub Issues 联系：
<https://github.com/Boulea7/slidespace-xr/issues>。

## English

SlideSpace is a fully offline, MIT-licensed PICO spatial slide player
(package `io.github.boulea7.slidespace`).

- The app declares **no network permission (no `INTERNET`) and zero runtime
  permissions** in its manifest; it never requests storage, camera, microphone,
  eye-tracking or hand-tracking permissions. The system file picker (SAF) and
  share intents provide system-mediated read-only access; the app never scans
  the whole device storage.
- There is **no account, sign-in, cloud sync, online sharing, analytics,
  advertising or crash-reporting SDK**. Slide content and presentation data are
  never collected or uploaded. The complete workflow (open a deck, flip pages,
  write notes, run the timer, use the laser/spotlight) works in airplane mode.
- A PDF opened through the system picker or a VIEW/SEND share (P0 accepts
  `application/pdf` only) is **copied** into the app-private directory
  `filesDir/slidespace/decks/` as a canonical copy named by the content
  SHA-256 (`<sha256>.pdf`). Importing the same bytes again reuses the same copy.
- Notes, bookmarks, resume position and per-page dwell statistics are stored as
  local JSON under `filesDir/slidespace/` (`notes/`, `bookmarks/`, `resume/`,
  `dwell/`) keyed only by the deck SHA-256. Writes use temp file + fsync + atomic
  rename with a `.bak` backup; a corrupt main file falls back to the backup, and
  if both are unreadable the files are quarantined as `.corrupt-<epoch>` and the
  app starts with empty data instead of crashing.
- The app **never alters or deletes your original files**. Deleting a deck
  removes only the in-app copy and its associated data. Use
  **Settings → Clear all data** to remove every deck copy and JSON under
  `filesDir/slidespace/`, or simply uninstall the app. `android:allowBackup` is
  `false`, so data is not included in system cloud backups.
- The app ships no third-party courseware, fonts or media; the original sample
  deck is generated on-device by code. The PICO Spatial SDK is a proprietary
  build-time/runtime platform dependency governed by the PICO platform terms;
  the SlideSpace application itself sends no data to any third party.

Questions? Open a GitHub Issue:
<https://github.com/Boulea7/slidespace-xr/issues>.

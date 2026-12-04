# 空间课件 SlideSpace

**SlideSpace（空间课件）** 是一款完全离线、MIT 开源的 PICO Space Pro 空间课件
播放器，使用 Kotlin + PICO Spatial SDK 6.3.4（Spatial Compose）构建。它把 PDF
课件投到纯白液态玻璃的 16:9「观众窗」（W1），并为演讲者提供第二个
「演讲者窗」（W2）：当前页大图、下一页预览、多行备注、单页计时与缩略图条；
另有 380 dp 设置子窗。所有操作都有**注视捏合 / 手柄射线 / 触屏指针 / 物理
键盘**四条等价通道，界面为简体中文与 English 全量双语。

- 包名：`io.github.boulea7.slidespace`；启动器标签：**空间课件 SlideSpace**
- 版本：`1.0`（versionCode 1）；许可：[MIT](LICENSE)，Copyright (c) 2026 Boulea7
- 仓库：<https://github.com/Boulea7/slidespace-xr>
- 隐私政策（中英）：<https://github.com/Boulea7/slidespace-xr/blob/main/PRIVACY.md>
- 问题与联系：<https://github.com/Boulea7/slidespace-xr/issues>
- 产品规格（实际交付）：[`docs/SPEC.md`](docs/SPEC.md)；3 分钟路演套件：
  [`docs/ROADSHOW.md`](docs/ROADSHOW.md)；键位表：[`docs/KEY_MAPPING.md`](docs/KEY_MAPPING.md)；
  真机稳定性清单：[`docs/SOAK_CHECKLIST.md`](docs/SOAK_CHECKLIST.md)

---

## 一、它能做什么（v1.0 P0 切片，十二项全部交付）

1. **打开 PDF**：系统文件选择器（SAF）或系统分享（VIEW/SEND，仅
   `application/pdf`）；损坏/加密 PDF 显示可执行的中文引导，不崩溃。
2. **私有库与去重**：导入时以 64 KB 缓冲边复制边算 SHA-256，原子写入
   `filesDir/slidespace/decks/<sha256>.pdf`；同一字节重复导入只存一份、
   索引去重；复制完成后不再访问原 URI。
3. **W1 观众窗**（Manifest `MainPlanarWindow`，Planar，默认 1280×720 dp）：
   纯白 16:9 画布无黑边、左右 12% 翻页热区、底部玻璃控制胶囊、状态条、
   续播卡、错误卡；页面位图经字节有界缓存（页 48 MiB / 缩略 16 MiB LRU，
   竖版页渲染宽封顶 1440 px）。
4. **四通道等价翻页**：注视捏合、手柄射线+扳机（摇杆）、触屏、物理键盘分发
   同一组 `SlideIntent`；纯 Kotlin `SlideController` 单一状态机 + 纯 reduce。
5. **激光与聚光灯**：三色激光（品牌青 `#12B5AC`、暖红 `#D24B5E`、琥珀
   `#B97E1F`），12 dp 柔光晕 + 2 dp 实芯，瞄准 40%、按住全亮、松手 3 秒
   淡出（系统减动效时静止）；聚光灯半径画布宽 **8%–25%（默认 14%）**，
   EvenOdd 浅白玻璃压暗圈外，绝不用黑纱/黑遮罩。
6. **W2 演讲者窗**（`WindowContainer("presenter")`，1000×760 dp）：当前页、
   下一页预览、备注编辑器、计时卡、缩略图条在同一状态流一次重组；关 W2
   不影响放映与计时。
7. **备注持久化**：中英多行备注停笔 500 ms 防抖写入原子 JSON，Ctrl/Cmd+S
   立即保存，`onStop` 强制 flush；`.bak` 备份与 `.corrupt-<epoch>` 隔离恢复。
8. **计时与 dwell**：单页目标 30–300 秒可调，暂停/重置；超时数字转红并显示
   「已超时 N 秒」+ 触觉 cue；逐页停留统计落盘。
9. **缩略图跳转**：缩略条焦点链 + 当前页 rim/页码双标记，键盘 Tab/方向/Enter
   可操作。
10. **续播**：重开同一课件提示「回到第 N 页？」，force-stop 后位置不丢。
11. **设置子窗**（380 dp，`Subwindow(Placement.Right)`）：语言即时切换、
    激光三色、聚光半径、计时目标、三档字号、高对比玻璃、减少动效、触觉开关、
    清除全部数据（二次确认）、关于（MIT/隐私/第三方/仓库）。
12. **中英双语 + 原创样片**：单一键表 zh/en 全量 parity；内置代码生成的
    **11 页**中英双语原创样片《10 分钟学会空间课件》（960×540 pt 确定性
    PDF，内容哈希有测试锁定）。

**P1 六项进度**：**S10 白纱遮屏、S11 书签用户面与 S13 最近课件书架/回首页/
删除确认宿主已交付（2026-12-05，见下「S13 最近课件书架」「S11 书签」
「S10 白纱」与 `docs/SPEC.md` §2）**；其余三项（S02 图片多选/文件夹树导入、
S15 三步引导、S17 字幕条）仍整组隐藏，无入口、无死键（字幕键 `C` 仍路由
`NONE`）。

### S13 最近课件书架 + GoHome + 删除确认宿主（已交付）

- 后端闭环早已就绪（`bootstrap` 把 `decks` 按 `lastOpenedAtEpochMs` 降序写入
  `state.decks`；`OpenDeck(id)` 重开会话；`DeleteDeck(hash)` →
  `ConfirmRequest.DeleteDeck` → `Confirm` 执行 `dataClear.deleteDeckData` +
  `library.remove`），本包补齐用户面：新增 `SlideIntent.GoHome`，纯 reduce
  只置 `phase = Phase.HOME`，**保留** deck 会话/当前页/书签/页面状态与渲染器
  （不关闭 PdfRenderer）；`SlideKeyBridge.slideKeyPreview` 新增
  `deckActive: () -> Boolean = { true }`，四条翻页路由在门控 false 时返回
  false 不消费——Audience 传 `state.phase == Phase.DECK`、Presenter 传
  `state.deck != null`、Settings 子窗传 `{ false }`，GoHome 后首页按键不会
  偷翻后台课件。
- 新增原创 24dp 线性 `SlideIcons.Home`（屋顶+房体+门）；W1 放映顶栏
  `DeckTopChrome` 品牌文字前加 Home `SlideIconButton`（`navHome`＝返回首页/
  Back to home，分发 `GoHome`）。
- 新增 `ui/home/RecentDeckShelf.kt`：标题 Row（`homeLibraryHeading`＝最近课件/
  Recent decks + 数量 chip）+ `Column`（父 HomeScreen 已 verticalScroll，
  不用 LazyColumn），每条全宽玻璃 Row（`slideGlassSurface(RadiusRow, GlassCard)`、
  `clickable(Role.Button)`、焦点上报、≥60dp）：56dp BrandSoft tile 按
  `DeckKind` 选原创图标（SAMPLE→`Sample`，PDF/IMAGES→`Pdf`）；
  `sourceName`（Semibold Ink1，单行 Ellipsis）+ `deckMeta`
  （`{pages} 页 · 最近打开 {time}` / `{pages} pages · opened {time}`，
  MetaSize Ink3）；尾部 Trash `SlideIconButton` 以 `deleteDeckA11y`
  （`删除课件「{name}」`）为描述分发 `DeleteDeck(id)`，与整行打开独立。
- 纯 JVM `SlideTimeFormat.formatRelative(epochMs, nowMs, RelativeLabels(...))`
  分桶：<60s 刚刚、<60min `{n} 分钟前`、<24h `{n} 小时前`、<7d `{n} 天前`、
  更早同年 `MM-dd` / 跨年 `yyyy-MM-dd`（可选 zone，测试用 UTC 固定时钟）。
- `HomeScreenContent` 内层列宽按 `decks` 空/非空切换 780dp / 1080dp；大标题
  空库显 `homeEmptyTitle`、有库显 `homeHasDecksTitle`（选择最近的课件继续/
  Pick a recent deck to continue）；`SampleDeckCard` 后、`ImportBar` 前插入
  书架（`onOpen=OpenDeck(id)`、`onDelete=DeleteDeck(id)`）；空库夹具路径
  视觉不变。
- W1 根 Box 在 `when(phase)` 之后挂载**全局确认宿主**：`state.confirm` 非空时
  铺 `BrandInk.copy(alpha=0.10f)` 冷压暗 scrim（非黑）+ 居中
  `ConfirmCard`（宽 0.55f）；`ConfirmCard` 新增 `deckName: String? = null`，
  抽出共享骨架，ClearAllData 用 `clearDataConfirm`，DeleteDeck 用
  `deleteDeckConfirm`（课件名两次，宿主按 hash 从 `state.decks` 解析
  sourceName，缺省回退 hash 前 12 字符）；Esc 经 `handleBack` 确认优先链
  取消。Settings 子窗旧调用默认参数兼容。
- 10 个新键按序加入冻结键表并 zh/en 同序同占位符（`navHome`、
  `homeHasDecksTitle`、`homeLibraryHeading`、`deckMeta`、`deleteDeckA11y`、
  `deleteDeckConfirm`、`timeJustNow`、`timeMinutesAgo`、`timeHoursAgo`、
  `timeDaysAgo`）。
- 证据：`HomeLibraryScreenshotTest` 产出
  `store/screens/real-audience-home-library-zh.png` / `-en.png`
  （1280×720dp → 2560×1440，三行书架 11 页·6 分钟前 / 24 页·3 小时前 /
  18 页·2 天前完整无裁切、EN 不溢出）与
  `real-audience-delete-deck-confirm-zh.png`（scrim + 确认卡）；
  `ConfirmCardScreenshotTest.realConfirmDeleteDeckChinese` 产出
  `real-confirm-delete-deck-zh.png`（560×460dp → 1120×920）；
  `RelativeTimeFormatTest` 6 例固定时钟桶边界；`SlideControllerTest`
  GoHome 两会话保留用例；`InteractionFocusGuardTest.s13…` 接线守卫；
  `tools/make_store_assets.py` 的 detail-1 源帧改用书架首页。

### S11 书签用户面（已交付）

- 后端沿用已锁定的原子 JSON `data/BookmarkStore.kt`（`bookmarks/<sha>.json`）：
  打开课件会话时加载书签集合，`ToggleBookmark`（当前页）与新增
  `ToggleBookmarkAt(index)`（面板任意页）经纯 reduce 增删、越界忽略，
  随后 `persistBookmarks(after)` 落盘；当前页码不因面板编辑而移动。
- W2 标题栏 Close 前新增两个原创 24dp 线性图标按钮：`SlideIcons.Bookmark`
  当前页书签开关（`selected = currentIndex in bookmarks`，选中态为
  BrandInk 实底 + 白 glyph，动作为 `ToggleBookmark`，与物理键 `K` 等价）；
  `SlideIcons.BookmarkList` 打开书签列表面板，书签非空时右上角有 18dp
  BrandInk 计数角标（白色数字 + 白边）。
- 新增 `ui/presenter/BookmarkPanel.kt`：380dp 宽、maxHeight 480dp 的
  `GlassStrong` 白玻璃卡（头部 Bookmark 图标 + `bookmarkPanelTitle` + Close；
  空态 `bookmarkPanelEmpty` 提示按 K）；非空时按页序 `sorted()` 逐行：
  BrandSoft  tile 内 Bookmark 图标、`bookmarkRowLabel`（`书签 · 第 {n} 页`）、
  整行 `Role.Button`（≥60dp、焦点上报）跳转 `JumpTo(i)` 并关面板，尾部
  Trash 按钮以 `deleteBookmarkA11y`（`移除第 {n} 页书签`）为 contentDescription
  分发 `ToggleBookmarkAt(i)`，面板保持打开并实时更新。
- 缩略图条 `ThumbTile` 容器 TopEnd 对书签页绘制 20dp BrandInk 圆底 +
  12dp InkOnBrand Bookmark 角标（3dp 内边距，不遮页码）；语义
  contentDescription 在页码后追加 `bookmarkMarked`（`已加书签`/`Bookmarked`）。
- 键位：`SlideKeyRouter` 新增第 19 条路由 `TOGGLE_BOOKMARK`，`KEYCODE_K`
  映射之（自动重复抑制；文本焦点时 K 归编辑器），`KEYCODE_C` 仍 `NONE`；
  W2 根键处理的 `onBack` 包成「面板开则先关面板，否则走原返回链」，
  Esc 先关书签面板。
- 证据：`BookmarkPanelScreenshotTest` 产出
  `store/screens/real-leaf-bookmark-panel-zh.png` / `-en.png`（420×560dp
  → 840×1120，三行/两行完整）；`WindowInnerScreenshotTest` 新增
  `real-window-presenter-bookmarks-zh.png`（2000×1520，面板三行不与
  缩略条重叠）；`real-window-presenter-zh/en.png` 与 `real-presenter-zh/en.png`
  重渲染带标题栏选中/计数角标与第 2/5/8 页角标；`real-thumb-strip-zh.png`
  传 `bookmarkedPages={1,4}` 重生成；全部过尺寸/方差/近黑 <1% 像素门。

### S10 白纱遮屏（已交付）

- 观众窗 16:9 纸面最上层覆盖 `#D1FFFFFF` 纯白纱 + 左上白色软渐变 + 1dp
  `EdgeLight` 圆角边框（半径随纸面 `RadiusRow`，父容器裁剪）；覆盖层根节点
  **没有** `clickable`/`pointerInput`，指针事件穿透，左右 12% 翻页热区与中央
  激光槽在遮屏中照常工作，`Flip` 后白纱标志保持、页码单调前进（有
  `SlideControllerTest.flipWhileVeilActiveStillAdvancesAndRenders` 锁定）。
- 首次开启且未确认风险时，居中 `GlassStrong` 风险卡（Warning 图标 +
  `veilRisk` 文案 + `SlideGlassButton(veilRiskAck, Check)`）；确认后写入
  `SlideSettings.veilRiskAcknowledged=true`（`SettingsStore` 键
  `veilRiskAcknowledged`，`optBoolean` 默认 false，schemaVersion 仍为 1，
  旧 JSON 向前兼容），之后开启只显示下方居中的非交互 `GlassPill` 提示
  `blankVeilOnHint`。
- 入口：控制条聚光灯按钮后新增原创 `SlideIcons.BlankVeil` 24dp 线性图标
  （圆角画框 + 三道折痕，区别于 Spotlight/Laser），选中态为 BrandInk 实底 +
  白色 glyph；物理键 `B` -> `KeyRoute.TOGGLE_BLANK_VEIL`（自动重复抑制；
  文本焦点时 B 仍归编辑器），`K`/`C` 拆出并保留 `NONE` 给书签/字幕。
- 证据：`BlankVeilScreenshotTest` 产出 `store/screens/real-window-audience-veil-zh.png`
  （已确认，2560×1440）与 `real-audience-veil-risk-zh.png`（风险卡），过
  尺寸/方差/近黑 <1% 像素门；两张帧均为全亮白纱、底层文字洗到不可读、
  无黑色遮罩。

**明确不做 / 延后**：PPTX/Keynote 导入（请先用 PowerPoint/WPS/Keynote
导出 PDF；宿主端转换仅二期评估，不捆绑外部进程）、3D 模型爆炸、云同步、
在线分享、持久笔迹批注、字幕网络转写、真机性能与 30 分钟 soak 报告
（由机主执行，仓库提供确定性 45 分钟 JVM 浸泡测试与真机清单）。

## 二、怎么用（ gaze / pinch / controller / keyboard ）

- **注视 + 捏合**：用 PICO 系统空间输入链注视按钮/热区，高亮后捏合；
  不需要任何运行时权限（Manifest 零 `uses-permission`、无 `INTERNET`）。
- **手柄**：射线指向控件，扳机点击；落在画布左右热区即翻页，摇杆左右翻页；
  激光/聚光工具激活时按住扳机拖动移动光点；翻页/激光锁定/超时/导入完成有
  分级触觉（可在设置关闭，平台不支持时静默）。
- **键盘（外接蓝牙/USB）**，完整表见 [`docs/KEY_MAPPING.md`](docs/KEY_MAPPING.md)：

| 按键 | 行为 |
| --- | --- |
| `→` / `PageDown` / `Space` | 下一页（焦点在按钮上时 Space 让位） |
| `←` / `PageUp` | 上一页 |
| `Home` / `End` | 第 1 页 / 最后一页 |
| `P` | 打开/关闭 W2 演讲者窗 |
| `S` | 打开设置（备注文本焦点时正常输入字母 S） |
| `T` / `R` | 计时暂停继续 / 重置当前段 |
| 按住 `L` + 方向键 | 激光移动（步长 0.02，按住 `Shift` 为 0.08），松开后 3 秒淡出 |
| `O` | 激光工具 ↔ 无工具切换；聚光灯用工具轨按钮选择 |
| `Esc` | 通用返回（W2 书签面板开时先关面板；关设置/子窗；文本焦点下也优先） |
| `Ctrl/Cmd+S` | 备注立即保存 |
| `B` | S10 白纱遮屏开关（遮罩指针透传，遮屏中仍可翻页；首次弹风险卡，确认后持久化） |
| `K` | S11 书签开关：标记/取消当前页（W2 标题栏书签按钮等价；书签列表面板可跳页/删除） |
| 顶栏 `Home` 按钮 | S13 返回最近课件书架（`GoHome` 只切相位、保留课件会话）；书架行 `Tab`/方向键可达、`Enter` 打开，行尾 Trash 独立触发删除确认；首页时翻页键被 `deckActive` 门控不消费 |
| `C` | 预留键（S17 字幕），当前切片路由 `NONE` 不消费 |

所有可点目标最小 60 dp；按钮有 `Role.Button` 与内容描述；提供三档字号、
高对比玻璃与减少动效开关。

## 三、隐私与权限

Manifest 声明 **零 `<uses-permission>`、无 `INTERNET`**（仅有
`android.hardware.vr.headtracking required=false` 可选特性与 PICO 元数据）；
`allowBackup=false`。无账号、登录、云同步、在线分享、统计分析、广告或崩溃
上报 SDK。课件与数据只写应用私有目录 `filesDir/slidespace/`，写入采用
临时文件 + fsync + 原子重命名 + `.bak`；原始文件永不修改或删除；
「设置 → 清除全部数据」二次确认后清空。完整中英政策见 [PRIVACY.md](PRIVACY.md)
与应用内「设置 → 关于 → 隐私政策」（`app/src/main/assets/legal/privacy.md`）。

## 四、构建与测试

要求 JDK 21（Temurin）、Android SDK Platform 35 与 build-tools 35.0.0、
Gradle 8.13 wrapper（已提交）。PICO Spatial SDK 工件从配置的
Google/Maven Central/Gradle Plugin Portal 与 PICO Maven 镜像解析；
依赖缓存齐备时可 `--offline`。

```sh
# 本机工具链（用 $HOME；提交文件不含机器绝对路径）
export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"

# 验收命令：271 个 JVM 测试（51 个测试类）+ release APK
./gradlew --offline testDebugUnitTest assembleRelease

# 完整矩阵（CI 同款）
./gradlew --offline :app:testDebugUnitTest :app:assembleDebug \
  :app:assembleRelease :app:assembleDebugAndroidTest

# 确定性 45 分钟浸泡（双种子、双跑哈希一致）
./gradlew --offline :app:testDebugUnitTest \
  --tests "io.github.boulea7.slidespace.state.SoakSimulationTest"

# 重新渲染 store/screens 的真实 Compose 帧（Roborazzi + Robolectric NATIVE）
./gradlew --offline :app:recordStoreScreens

# 空间 UI 严格 lint（0 error / 0 warning）
node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .

# Python 工具测试与资产台账
python3 -I -m unittest discover -s tools
python3 -I tools/check_assets.py

# Vibe Lab 清单检查（需 pyyaml；官方 starter 检查器亦可）
python3 -I tools/vibelab_check.py .
```

`local.properties`（git-ignored）只需 `sdk.dir=<你的 Android SDK 路径>`。

测试分层：

- **纯 Kotlin 内核**（domain/state/import/data）：控制器 30 例（含 S11
  任意页书签 2 例与 S13 GoHome 会话保留 2 例）、键位路由 15 例、
  相对时间分桶 6 例、PointerMath 11 例、原子存储/四类 Store（`SettingsStoreTest` 7 例含 S10
  `veilRiskAcknowledged` 往返与旧 JSON 默认 false）、SHA-256 导入、缓存字节预算、
  渲染宽度策略、Manifest 契约、i18n parity、法律资产等；`DomainPurityTest`
  禁止 `domain/` 依赖 Android。
- **Roborazzi 截图/像素门**：只渲染两个窗口与叶子 composable 的**纯 Compose
  内层树**（绝不渲染 Spatial 容器）；每个 PNG 校验尺寸、非空白方差与近黑
  占比；15 张激光角点×三色帧断言精确颜色，聚光帧断言压暗/无纯黑；S10 白纱
  成对帧（已确认提示胶囊 / 首次风险卡）断言全帧明亮、近黑 <1%、底层文字
  洗到不可读。
- **SoakSimulationTest**：2700 tick（45 模拟分钟）双种子，生产控制器 +
  真实 stores + 确定性夹具，覆盖翻页 ≥240、指针移动 ≥200、备注 ≥40、
  书签 ≥20、W2 开关 ≥30、语言切换 ≥9、三次 force-stop 重建、`.bak` 恢复与
  双坏隔离、48/16 MiB 缓存账本、最终 ClearAll。
- **androidTest**：`SamplePdfBuilder` 等依赖 `PdfDocument`/`PdfRenderer`
  的检查为 instrumented 编译/运行门（JVM 侧只测 `SampleDeckContent` 数据）。
- 测试不依赖本机 git 身份、远端有无或全新 CI 之外的机器状态。

## 五、验证状态：已验证 vs 待真机（诚实清单）

**已在本机/CI 证据中验证**：上述 271 个 JVM 测试 0 失败（2026-12-05 S13
增量复跑；S11 后 258/49，S13 +13：新增 `RelativeTimeFormatTest` 6 例、
`HomeLibraryScreenshotTest` 3 帧、控制器 GoHome 2 例、S13 接线守卫 1 例、
DeleteDeck 确认卡帧 1 例，新增 2 个测试类）；debug/release/
androidTest APK 任务可构建（release 未签名 APK 约 24.6 MiB，仅 arm64-v8a，
zipalign `-P 16` 与 16 KB ELF 对齐通过）；spatial-lint strict 对 148 文件
0 error/0 warning；Vibe Lab 检查器（starter 与仓库内两份）`PASS 25 · WARN 1
（gitignored local.properties）· FAIL 0`；资产台账 22/22、`store/screens/`
56 张 `real-*.png` 全部可解码（含 S13 书架/删除确认四帧与 S11 书签三帧）；
R1001 官方图标检查 `FAIL=0 WARN=0`；CI 工作流覆盖四门 Gradle 任务、lint、
Python 工具、清单/资产/IP/泄漏/许可门禁与占位符扫描。

**待机主在 PICO Space Pro 上执行（仓库不代跑 adb、不声称已完成）**：
真机凝视/捏合与手柄射线手感、SAF 各提供者行为、复杂 PDF 的渲染耗时与
内存/热/帧率、30 分钟 R1–R6 六轮 soak（0 崩溃/0 ANR 门槛，协议与
风险→代码表见 [`docs/SOAK_CHECKLIST.md`](docs/SOAK_CHECKLIST.md)，
报告模板 `docs/soak-slidespace-template.md`）、真机截图/录屏替换商店帧、
Vibe Lab 提交。PPTX 导入与字幕网络转写明确延后。

## 六、商店图标与物料

`store/` 遵循矩阵兄弟仓布局：`icon-1024.png/.jpg`、
`poster-2560x1440.jpg`、`square-poster-1024.jpg`、`detail-1..5.jpg`
（均 2560×1440）、`screens/`（56 张 `real-*.png` Roborazzi 帧，含 S10
白纱成对帧 `real-window-audience-veil-zh.png` /
`real-audience-veil-risk-zh.png`、S11 书签帧
`real-leaf-bookmark-panel-zh/en.png` /
`real-window-presenter-bookmarks-zh.png`、S13 书架帧
`real-audience-home-library-zh/en.png` /
`real-audience-delete-deck-confirm-zh.png` /
`real-confirm-delete-deck-zh.png`，+ 4 张 `shell-*.png`）。detail-1 源帧
已切换为 S13 书架首页，detail-2/4 的 W1 帧带顶栏 Home 按钮，detail-3 与
宽海报的 W2 帧带 S11 书签角标/计数。R1001 三层 1024 PNG + SDF 掩码在
`app/src/main/res/drawable-nodpi/`（`drawable/` 有字节一致镜像供官方
检查器扫描），192 px 启动器在 `mipmap-xxxhdpi/`。所有位图由原创 Pillow
管线生成（Pillow 仅作者期依赖，不进 APK）：

```sh
uv run --no-project --with pillow python3 -I tools/make_app_icons.py
uv run --no-project --with pillow python3 -I tools/make_store_assets.py
python3 -I tools/check_assets.py
# 官方 R1001 契约（starter 检出）：
python3 -I "$VIBELAB_STARTER/tools/make_icon.py" --root "$PWD" --check
```

物料与 `ASSET_CREDITS.md` 一一对应；无第三方美术、图标包或打包字体。

`store/screens/` 里所有出现课件页的帧（W1 观众窗、W2 演讲者窗、缩略图条、
当前页 pane 等）都不是灰条占位：截图夹具
`StoreScreenFixtures.FixturePageImageProvider` 把锁定的 11 页中英双语
`SampleDeckContent` 交给与样片 PDF 完全相同的
`app/src/main/kotlin/io/github/boulea7/slidespace/sample/SampleSlideArtRenderer.kt`
（固定 960×540 坐标空间）按令牌尺寸缩放栅格化。因此商店截图、
`detail-1..5.jpg`、`poster-2560x1440.jpg` 与随包样片 PDF 出自同一套原创
设计，夹具页数与 `SampleDeckContent.PAGE_COUNT` 对齐为 11。

## 七、仓库布局与贡献

```
app/src/main/kotlin/io/github/boulea7/slidespace/
  SlideApplication.kt      # 进程入口、容器与生命周期 flush、窗口图启动
  platform/                # SlideActivity（SpatialLaunchActivity）、容器/启动
  ui/SlideRoot.kt          # surface id、密度、触觉桥、Audience/Presenter 壳树
  tokens/SlideTokens.kt    # 纯白液态玻璃令牌与 slideGlassSurface/slideHitTarget
  i18n/                    # AppLanguage、SlideCopy zh/en、SlideI18n
  spatial/                  # 触觉配置与 SlideSpatialHaptics/HapticPort 桥
  ui/audience/             # SlideCanvas、LaserCanvas、SpotlightCanvas、射线映射
  ui/presenter/            # PresenterScreen、TimerCard、NotesEditor、ThumbnailStrip
  ui/settings/             # SettingsSubwindowContent
  ui/LegalScreen.kt       # 法律索引/阅读器 + RepositoryRow
  domain/                  # 纯 Kotlin 内核（无 Android import）
  state/                   # SlideController、intent/reduce、SoakSimulation 之外的状态
  data/                    # 原子 JSON stores、DeckLibrary、缓存账本
  import/ render/ sample/  # SHA-256 导入、PDF 渲染/缓存、原创样片
  app/input/               # SlideKeyRouter 物理键仲裁
app/src/test/kotlin/...     # JVM 单测 + Roborazzi 截图/像素门 + SoakSimulationTest
app/src/androidTest/...    # instrumented 编译/运行门
app/src/main/res/          # strings（默认 en / values-zh-rCN）、R1001 数组、图层、图标
app/src/main/assets/legal/ # privacy.md（中英）+ MIT.txt + third_party.md
store/                     # 商店物料与 screens/
docs/                      # SPEC.md、ROADSHOW.md、SOAK_CHECKLIST.md、KEY_MAPPING.md
tools/                     # 资产管线、check_assets、vibelab 检查器、spatial-lint
scripts/                   # check-ip-gate.sh、zero-leak-audit.sh、verify-licenses.sh
.github/workflows/ci.yml   # JDK21 + Android SDK 35 全矩阵
```

问题与 PR 欢迎到 <https://github.com/Boulea7/slidespace-xr/issues>。
提交信息使用 `feat:/fix:/test:/docs:/chore:` 前缀且不带任何 trailer 行；
贡献即视为按 MIT 许可授权。

---

# English summary

**SlideSpace** is a fully offline, MIT-licensed PICO Space Pro spatial PDF
lecturer built with Kotlin and the PICO Spatial SDK 6.3.4. It shows a
pure-white liquid-glass 16:9 **Audience window (W1, 1280×720 dp)** for the
projected slides and a second **Presenter window (W2, 1000×760 dp)** with the
current page, next-page preview, bilingual notes, per-page dwell timer and
thumbnail strip, plus a 380 dp settings subwindow. Every action has equivalent
gaze+pinch, controller ray+trigger, touch/pointer and physical-keyboard paths
(the full map is in `docs/KEY_MAPPING.md`); the UI is fully bilingual
(简体中文 / English) from one string table.

**What it does (v1.0 P0, all shipped and tested):** open PDFs via SAF or
`application/pdf` VIEW/SEND share; copy imports into app-private storage named
by content SHA-256 with dedup; four-channel page turning through one pure-Kotlin
`SlideController`; three-colour laser (`#12B5AC`/`#D24B5E`/`#B97E1F`) with
glow/fade and a spotlight with an 8–25% (default 14%) white-glass EvenOdd mask
(never black); notes with 500 ms debounce, Ctrl+S and atomic JSON plus `.bak`/
`.corrupt` recovery; dwell timer with overtime colour/haptics; thumbnail jump;
resume prompt; settings (language, laser colour, spotlight radius, timer target,
text scale, high contrast, reduce motion, haptics, clear-all with confirm);
zh/en parity; and an original code-generated 11-page bilingual sample deck.
**S10 blank veil is shipped (2026-12-05)**: a pointer-transparent white veil
over the 16:9 paper (root has no clickable/pointerInput, so side flip zones
keep turning pages while the veil is on), a first-use bright-veil risk card
with a persisted acknowledgement (`settings.veilRiskAcknowledged`, schema
version stays 1), a non-interactive hint pill afterwards, an original
`BlankVeil` linear icon in the control bar and the `B` key route
(`K`/`C` stay reserved `NONE`); pixel-gated frames
`real-window-audience-veil-zh.png` / `real-audience-veil-risk-zh.png`.
**S11 bookmarks are shipped (2026-12-05)**: the `K` key and the W2
title-bar Bookmark button toggle the current page (selected BrandInk state),
a 380dp GlassStrong `BookmarkPanel` lists sorted bookmarks with jump/remove
rows and a count badge, thumbnail tiles draw a 20dp BrandInk bookmark badge
with a `Bookmarked` semantics suffix, and Esc closes the panel first; new
pixel-gated frames `real-leaf-bookmark-panel-zh/en.png` and
`real-window-presenter-bookmarks-zh.png`.
**S13 recent-library home is shipped (2026-12-05)**: the W1 deck chrome has an
original Home button dispatching `GoHome`, which switches to the HOME shelf
while preserving the deck session/page/bookmarks/renderer; the key bridge
gates the four flip routes with `deckActive` (Audience = DECK phase,
Presenter = deck present, Settings = off) so home keys never turn the
background deck. The new `RecentDeckShelf` renders full-width glass rows
(56dp BrandSoft kind tile, semibold name + `{pages} pages · opened {time}`
meta with pure-JVM relative buckets, independent Trash button with
`deleteDeckA11y`); Home widens to 1080dp with a "Pick a recent deck to
continue" title when decks exist. A global Audience confirm host renders the
shared `ConfirmCard` for both ClearAllData and DeleteDeck (deck name twice,
cool 10% BrandInk scrim, never black). New pixel-gated frames
`real-audience-home-library-zh/en.png` (2560×1440),
`real-audience-delete-deck-confirm-zh.png` and
`real-confirm-delete-deck-zh.png` (1120×920); detail-1 now leads with the
library shelf.
The remaining P1 features (image multi-select/folder-tree import S02,
three-step onboarding S15, subtitle strip S17) are intentionally hidden in
this cut (`C` stays `NONE`); PPTX import, 3D explosion, cloud sync and
online sharing are out of scope.

**Privacy:** the manifest declares zero `<uses-permission>` and no `INTERNET`;
there is no account, analytics, advertising or crash SDK; all data stays in
`filesDir/slidespace/`; original files are never modified. See
[PRIVACY.md](PRIVACY.md) (bilingual) and the in-app legal bundle.

**Build & test (offline, JDK 21 + Android SDK 35):**

```sh
export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew --offline testDebugUnitTest assembleRelease
node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .
python3 -I tools/check_assets.py
python3 -I tools/vibelab_check.py .
```

Verified on this machine/CI: **271 JVM tests across 51 classes, 0 failures**
(2026-12-05 S13 increment; S11 was 258/49, S13 adds 13 tests and 2 classes:
6 relative-time buckets, 3 library frames, 2 GoHome controller cases, 1 S13
wiring guard, 1 DeleteDeck card frame), including Roborazzi
real-Compose-tree screenshot/pixel gates (the seeded 2700-tick/45-minute
dual-seed `SoakSimulationTest`, the 11-page real sample-art fixture tests,
the two S10 blank-veil frames, the three S11 bookmark frames and the four
S13 library/confirm frames), debug/release/androidTest
APK tasks, strict spatial-lint (148 files, 0/0), the Vibe Lab checker
(PASS 25 / WARN 1 for gitignored `local.properties` / FAIL 0 on both the
starter and vendored checkers), the 22-item
asset ledger (56 `real-*.png` screen frames) and the official R1001 icon check
(`FAIL=0 WARN=0`); the release
APK is ~24.6 MiB, arm64-v8a only, 16 KB-aligned.

**Not yet verified (honest boundary):** real-headset gaze/pinch and controller
feel, SAF provider behaviour, real PDF render latency/memory/thermal, and the
30-minute R1–R6 headset soak (0 crash/ANR gate) are executed by the device
owner using `docs/SOAK_CHECKLIST.md`; store frames are JVM Roborazzi renders
of the real Compose trees, not device photos. Store assets live in `store/`
(icon 1024, 2560×1440 poster and five detail JPGs, 1024 square poster, 56
screen PNGs) and are produced by the original Pillow pipelines in `tools/`.

**License:** MIT, Copyright (c) 2026 Boulea7. Repository and contact:
<https://github.com/Boulea7/slidespace-xr> (Issues). Product spec:
[`docs/SPEC.md`](docs/SPEC.md); 3-minute pitch and 10 Q&A:
[`docs/ROADSHOW.md`](docs/ROADSHOW.md).

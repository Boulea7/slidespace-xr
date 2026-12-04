# 空间课件 SlideSpace — 实际交付产品规格（SPEC v1.0）

> 本文件描述 2026-12-04 仓库 `main` 上**真实存在并通过门禁**的 SlideSpace v1.0
> （包名 `io.github.boulea7.slidespace`，启动器标签「空间课件 SlideSpace」，
> versionName `1.0`，MIT，Copyright (c) 2026 Boulea7）。上游完整草案
> `pico-space-pro-kit-claude/docs/clones/slidespace-SPEC.md`（WP1–WP10 排期、
> P1 线与风险表）是设计依据；本文件只写代码、测试与物料中可核对的事实，
> 不把计划中的 P1/真机项写成已完成。

## 1. 产品定义

SlideSpace 是面向 PICO Space Pro（PICO OS 6 / Spatial SDK 6.3.4）的**纯离线
双窗 PDF 课件播放器**：

- 从系统文件选择器（SAF）或系统分享（`ACTION_VIEW`/`ACTION_SEND`，仅
  `application/pdf`）打开 PDF；导入时把字节复制进应用私有目录并以内容
  SHA-256 命名去重。
- W1「观众窗」是 1280×720 dp 的纯白液态玻璃 16:9 画布，负责放映、翻页、
  激光与聚光灯；W2「演讲者窗」是 1000×760 dp 的演讲台，负责当前页大图、
  下一页预览、多行备注、单页计时与缩略图条；另有 380 dp 设置子窗。
- 注视+捏合、手柄射线+扳机、物理键盘、触屏指针四条输入通道分发同一组
  `SlideIntent`，行为等价；每个 gaze/pinch 动作都有键盘与手柄兜底。
- 全量中英双语（一个键表 + `I18nParityTest` 锁键集合与占位符），Manifest
  零 `uses-permission`、无 `INTERNET`，无账号/网络/统计 SDK。

## 2. 范围：P0 十二项（已交付）、S10 白纱 / S11 书签 / S13 最近库首页（2026-12-05 交付）与 P1 剩余三项（未交付）

P0 切片对应赛事中国区提交线，全部有代码与测试：

| 编号 | 功能 | 主要代码位置 | 验证 |
| --- | --- | --- | --- |
| S01 | PDF 打开（SAF/分享入口、损坏/加密可执行引导） | `ui/audience/`、`import/`、`render/` | `IntentIngressClassifierTest`、`DeckImporterTest`、真机待验 |
| S03 | 导入复制 + SHA-256 哈希库与去重 | `import/DeckImporter.kt`、`data/DeckLibrary.kt` | `DeckImporterTest`(9)、`DeckLibraryTest`(6)、Soak |
| S04 | W1 白画布 + 四通道等价翻页 | `ui/audience/SlideCanvas.kt`、`domain/PointerMath.kt`、`app/input/SlideKeyRouter.kt` | `SlideControllerTest`(30)、`PointerMathTest`(11)、`SlideKeyRouterTest`(15) |
| S05 | W2 演讲者窗（当前/下一页/备注/计时/缩略同次重组） | `ui/presenter/PresenterScreen.kt` 等 | `PresenterLeafScreenshotTest`、`WindowInnerScreenshotTest` |
| S06 | 多行备注 + 500 ms 防抖 + Ctrl+S/onStop 原子落盘 | `data/NotesStore.kt`、`ui/presenter/NotesEditor.kt` | `NotesStoreTest`(7)、`NotesEditorScreenshotTest` |
| S07 | 单页 dwell 计时、暂停/重置、超时变色与文字 | `domain/DwellTimer.kt`、`ui/presenter/TimerCard.kt` | `DwellTimerTest`(7)、`TimerCardScreenshotTest`、`TimeFormatTest` |
| S08 | 三色激光 + 可调半径聚光灯 + 控制器触觉 | `ui/audience/LaserCanvas.kt`、`SpotlightCanvas.kt`、`ControllerRayMapping.kt`、`spatial/` | `LaserCanvasScreenshotTest`（15 帧像素门）、`SpotlightCanvasScreenshotTest`、`ControllerRayMappingTest`(4)、`SlideSpatialHapticsTest`(5) |
| S09 | 缩略图条跳转与焦点链 | `ui/presenter/ThumbnailStrip.kt`、`render/PageCache.kt` | `ThumbnailStripScreenshotTest`、`PageCacheTest`(7)、`RenderWidthPolicyTest`(8) |
| S12 | 续播位置与「回到第 N 页？」 | `data/ResumeStore.kt`、`ui/audience/ResumeCard.kt` | `ResumeStoreTest`(5)、`SlideControllerTest` |
| S14 | 380 dp 设置子窗（语言/激光色/聚光半径/计时目标/字号/高对比/减动效/触觉/清数据/法律） | `ui/settings/SettingsSubwindow.kt`、`data/SettingsStore.kt` | `SettingsStoreTest`(6)、`SettingsScreenshotTest`(3)、`ManifestContractTest`(7) |
| S16 | zh/en 全键表 parity、切换不重建 Activity | `i18n/`、`res/values*` | `I18nParityTest`(3)、`SlideStringsSkeletonTest`(6)、双语 Roborazzi 成对帧 |
| S18 | 代码生成原创样片《10 分钟学会空间课件》 | `sample/SampleDeckContent.kt`（11 页）、`sample/SamplePdfBuilder.kt`（androidTest 编译门） | `SampleDeckContentTest`(7)（锁 10–12 页与内容 SHA）、`SamplePdfBuilderInstrumentedTest` |
| S10 | 白纱遮屏（2026-12-05 交付，原 P1 六项之一提前落地）：`BlankVeilFill=#D1FFFFFF` 白纱 + 左上白色软渐变 + 1dp `EdgeLight` 圆角边框；覆盖层根节点无 `clickable`/`pointerInput`，事件穿透，遮屏中两侧翻页热区照常翻页；首次未确认风险时居中 `GlassStrong` 风险卡（Warning + `veilRisk` + `SlideGlassButton(veilRiskAck, Check)`），确认后持久化；已确认时下方居中非交互 `GlassPill` 提示 `blankVeilOnHint`；控制条聚光灯后新增 `SlideIconButton(SlideIcons.BlankVeil, …, selected=blankVeil)`，`B` 键等价 | `ui/audience/BlankVeil.kt`、`ui/audience/SlideCanvas.kt`（`veilVisible/veilRiskAcknowledged/onAcknowledgeRisk`）、`ui/audience/AudienceScreen.kt`（接 `state.blankVeil` 与 `settings.veilRiskAcknowledged`，确认走 `UpdateSettings`）、`ui/audience/AudienceControls.kt`、`ui/components/SlideIcons.kt`（原创 `BlankVeil` 24dp 线性图标：圆角画框 + 三道折痕）、`app/SlideState.kt`（`SlideSettings.veilRiskAcknowledged=false`）、`data/SettingsStore.kt`（键 `veilRiskAcknowledged`，`optBoolean` 默认 false，`SCHEMA_VERSION` 仍为 1）、`app/input/SlideKeyRouter.kt`（`KeyRoute.TOGGLE_BLANK_VEIL`，`KEYCODE_B`；`KEYCODE_K/KEYCODE_C -> NONE`）、`ui/input/SlideKeyBridge.kt`、`i18n/SlideStrings.kt`（4 键 zh/en 同序） | `BlankVeilScreenshotTest`（`real-window-audience-veil-zh.png` 已确认 2560×1440、`real-audience-veil-risk-zh.png` 风险卡，过尺寸/方差/近黑 <1% 门）、`SlideKeyRouterTest.bKeyRoutesToToggleBlankVeilAndKKeyTogglesBookmarkWhileCStaysNone` 与 `routeSetIsTheFrozenNineteenValues`（19 路由冻结清单）、`SlideControllerTest.flipWhileVeilActiveStillAdvancesAndRenders`、`SettingsStoreTest` 往返 + 旧 schemaVersion 1 JSON 缺键默认 false、`InteractionFocusGuardTest.s10BlankVeilIsWired…`、`SlideStringsSkeletonTest` 键序 |
| S11 | 书签用户面（2026-12-05 交付，原 P1 六项之一）：后端 `data/BookmarkStore.kt` 原子 JSON 与 `SlideController.openDeckSession` 加载 `state.bookmarks`、`ToggleBookmark`（当前页）reduce+`persistBookmarks` 已锁定；本包新增 `SlideIntent.ToggleBookmarkAt(index)`（deck 非空时按任意 0-based index 增删、越界忽略、落盘 `bookmarks/<sha>.json`，当前页不变）；W2 标题栏 Close 前新增原创 `SlideIcons.Bookmark` 当前页开关（`selected=currentIndex in bookmarks`，BrandInk 实底白 glyph）与 `SlideIcons.BookmarkList` 面板按钮（书签非空时右上 18dp BrandInk 计数角标）；新增 `ui/presenter/BookmarkPanel.kt`（380dp 宽 / maxHeight 480dp `GlassStrong` 卡，头部图标+标题+Close，空态 `bookmarkPanelEmpty`，非空 `sorted()` 滚动行：BrandSoft tile+Bookmark 图标、`bookmarkRowLabel`、整行 `Role.Button` ≥60dp + 焦点上报 → `JumpTo(i)` 并关面板，尾部 Trash `SlideIconButton` 以 `deleteBookmarkA11y` 为描述 → `ToggleBookmarkAt(i)`）；`ThumbnailStrip.ThumbTile` TopEnd 20dp BrandInk 圆底 + 12dp InkOnBrand Bookmark 角标，语义追加 `bookmarkMarked`；`SlideKeyRouter` 新增第 19 条路由 `TOGGLE_BOOKMARK`（`KEYCODE_K`，重复抑制；文本焦点归编辑器），`KEYCODE_C` 仍 `NONE`；W2 `onBack` 包成面板开则先关面板（Esc 优先关面板）；6 个新键 zh/en 同序同占位符 | `ui/presenter/BookmarkPanel.kt`、`ui/presenter/PresenterScreen.kt`（`initialBookmarkPanelOpen` 测试接缝、面板叠层、Esc 包装）、`ui/presenter/ThumbnailStrip.kt`、`ui/components/SlideIcons.kt`（原创 `Bookmark` 缎带 + `BookmarkList`）、`app/SlideIntent.kt`、`app/SlideController.kt`、`app/input/SlideKeyRouter.kt`、`ui/input/SlideKeyBridge.kt`、`i18n/SlideStrings.kt`（6 键） | `BookmarkPanelScreenshotTest`（`real-leaf-bookmark-panel-zh/en.png` 840×1120）、`WindowInnerScreenshotTest.presenterBookmarkPanelChinese`（`real-window-presenter-bookmarks-zh.png` 2000×1520）、`ThumbnailStripScreenshotTest`（`real-thumb-strip-zh.png` 角标）、`SlideKeyRouterTest.kKeyTogglesBookmarkRoute` 与三处 K 断言改路由（19 路由冻结）、`SlideControllerTest.toggleBookmarkAtChangesArbitraryPageAndPersists` + 无 deck no-op、`InteractionFocusGuardTest.s11BookmarkSurfaceIsWired…`、`SlideStringsSkeletonTest` 键序；全部新帧 nearBlack=0 |
| S13 | 最近课件书架 + GoHome + DeleteDeck 确认宿主（2026-12-05 交付，原 P1 六项之一）：后端 `bootstrap` 已按 `lastOpenedAtEpochMs` 降序写 `state.decks`，`OpenDeck(id)` 重开会话、`DeleteDeck(hash)`→`ConfirmRequest.DeleteDeck`→`Confirm` 执行 `dataClear.deleteDeckData`+`library.remove` 早已锁定；本包补齐用户面——新增 `SlideIntent.GoHome`，纯 reduce 仅 `s.copy(phase = Phase.HOME)`，保留 deck/currentIndex/bookmarks/pageStates 与渲染器（不关 PdfRenderer），runSideEffects 为 Unit；`SlideKeyBridge.slideKeyPreview` 新增 `deckActive: () -> Boolean = { true }`，`FLIP_NEXT/PREV/FIRST/LAST` 在 false 时返回 false 不消费，三调用点分别传 Audience `state.phase == Phase.DECK`、Presenter `state.deck != null`、SettingsSubwindow `{ false }`；`ui/components/TimeFormat.kt` 新增纯 JVM `RelativeLabels` 与 `formatRelative(epochMs,nowMs,labels,zone)`（<60s 刚刚 / <60min `{n} 分钟前` / <24h `{n} 小时前` / <7d `{n} 天前` / 更早同年 MM-dd、跨年 yyyy-MM-dd，未来时间钳制）；`SlideIcons.Home` 原创屋顶+房体+门 24dp 线性图标；新增 `ui/home/RecentDeckShelf.kt`（标题 `homeLibraryHeading`+数量 chip；`Column` spacedBy 8/12 的全宽玻璃行 `slideGlassSurface(RadiusRow,GlassCard)` + `clickable(Role.Button)` + `slideControlFocusReport` + ≥60dp；56dp BrandSoft `RadiusTile` 按 `DeckKind` 选 `Sample`/`Pdf`；sourceName Semibold Ink1 单行 Ellipsis + `deckMeta`（`{pages}`+`{time}`）MetaSize Ink3；尾部 Trash `SlideIconButton` 以 `deleteDeckA11y`（`删除课件「{name}」`）为描述 → `DeleteDeck(id)`，整行 → `OpenDeck(id)`）；`HomeScreenContent` 内层列宽按 decks 空/非空切 780/1080dp、标题切 `homeEmptyTitle`/`homeHasDecksTitle`、SampleDeckCard 后 ImportBar 前挂书架（空库路径视觉不变）；`AudienceScreen.DeckTopChrome` 品牌 Text 前加 Home 按钮（`navHome` → GoHome），根 Box `when(phase)` 后加全局确认宿主（`BrandInk.copy(alpha=0.10f)` scrim + Center + `ConfirmCard` 宽 0.55f，deckName 按 hash 从 state.decks 解析）；`ConfirmCard` 新增 `deckName:String?=null` 并抽共享骨架，ClearAllData 用 `clearDataConfirm`、DeleteDeck 用 `deleteDeckConfirm`（`{name}` 两次，缺省 hash.take(12)），Settings 旧调用默认参数兼容；10 个新键 zh/en 同序同占位符 | `app/SlideIntent.kt`、`app/SlideController.kt`、`ui/input/SlideKeyBridge.kt`、`ui/audience/AudienceScreen.kt`、`ui/home/HomeScreen.kt`、`ui/home/RecentDeckShelf.kt`（新）、`ui/components/ConfirmCard.kt`、`ui/components/TimeFormat.kt`、`ui/components/SlideIcons.kt`、`ui/presenter/PresenterScreen.kt`（deckActive）、`ui/settings/SettingsSubwindow.kt`（deckActive=false）、`i18n/SlideStrings.kt`（10 键）、`tools/make_store_assets.py`（shots[home] 切书架帧）、`tools/check_assets.py`（REQUIRED_SCREENS +4） | `HomeLibraryScreenshotTest`（`real-audience-home-library-zh/en.png` 2560×1440 三行完整、`real-audience-delete-deck-confirm-zh.png`）、`ConfirmCardScreenshotTest.realConfirmDeleteDeckChinese`（`real-confirm-delete-deck-zh.png` 1120×920）、`RelativeTimeFormatTest`(6) 固定 UTC 桶边界、`SlideControllerTest.goHomeReturnsToHomePhaseButKeepsDeckSession` + `goHomeFromHomeIsHarmless`、`InteractionFocusGuardTest.s13RecentLibraryHomeGoHomeAndDeleteConfirmAreWired`（deckActive 4 守卫计数与全部接线）、`SlideStringsSkeletonTest` 键序（冻结表 107 键）；recordStoreScreens 56 帧全部 nearBlack=0 |

**P1 剩余三项（代码内核可能预留意图，但包内无入口、无按钮、无键位注册，
按切线纪律整组隐藏）**：S02 图片多选/文件夹树导入；
S15 三步引导；S17 字幕条（本地 fake cue；`C` 键预留 `NONE`）。
原 P1 六项中的 **S10 白纱遮屏、S11 书签用户面与 S13 最近库首页/GoHome/
删除确认宿主已于 2026-12-05 交付**（见上表 S10/S11/S13 行与 §4/§8 证据）。

**明确不在范围且无入口**：PPTX/Keynote 导入（README 指引先用
PowerPoint/WPS/Keynote 导出 PDF）、3D 模型爆炸、云同步、在线分享、
持久笔迹批注、字幕网络转写、真机性能/soak 数据（由机主按
`docs/SOAK_CHECKLIST.md` 执行）。

## 3. 窗口与信息架构

| 表面 | 容器 / 标识 | 尺寸 | 内容 |
| --- | --- | --- | --- |
| W1 观众窗 | Manifest `pico.spatial.windowcontainer.id=MainPlanarWindow`，`style=1`(Planar)，默认 `1280x720dp`；代码 surface id `audience` | 1280×720 dp（xhdpi 截图 2560×1440） | 首页空库/样片卡、S13 最近课件书架（非空时列宽 1080dp、三行玻璃卡片+相对时间+删除）、16:9 页面画布、左右 12% 翻页热区、底部控制胶囊、状态条、续播卡、错误卡、激光/聚光 Canvas、DECK 顶栏 Home 按钮、全局 DeleteDeck/ClearAllData 确认宿主 |
| W2 演讲者窗 | `WindowContainer("presenter")`，Automatic resize | 1000×760 dp（截图 2000×1520） | 标题栏、当前页大图（第 N/12 页夹具）、计时卡（目标 30–300 s）、备注编辑器、下一页预览、「下一页」主按钮、缩略图条 |
| 设置子窗 | 原生 `Subwindow(Placement.Right)` | 380 dp 宽、高随内容（截图宿主 380×1480 dp → 760×2960） | 语言分段、显示偏好（激光三色、聚光 8–25% 默认 14%、计时目标、三档字号、高对比玻璃、减少动效、触觉）、清除全部数据（二次确认）、关于（MIT/隐私/第三方/仓库行） |
| 法律页 | `LegalScreen`（设置内与法律索引复用） | 380 dp 面板 | 随包 `assets/legal/MIT.txt`、`third_party.md`、`privacy.md`（中英双语），可滚动阅读 |

三个表面 collect 同一个进程级 `SlideController`（单一 `StateFlow<SlideState>`
+ 纯 `reduce` + 封闭 `SlideIntent` 集合）；关 W2 只置 `presenterOpen=false`，
控制器、渲染器、缓存与 W1 全部存活。`SlideActivity` 为 `singleTask` 并在
`configChanges` 中覆盖密度/方向/键盘等变化，语言切换不重建 Activity。

## 4. 关键交互口径（与 `docs/KEY_MAPPING.md` 一致）

- 翻页：`←/PageUp` 上一页，`→/PageDown/Space` 下一页（忽略长按重复；
  焦点在控件上时 Space 让位），`Home/End` 首末页。
- 窗口与工具：`P` 开关 W2；`S` 开设置（备注文本焦点时正常输入）；
  `T` 暂停/继续计时；`R` 重置当前段；按住 `L` 进入激光移动，方向键以
  0.02/次（Shift 0.08）移动归一化光点；`O` 在 NONE/LASER 间切换，
  聚光灯由工具轨按钮选择；`B` 切换 S10 白纱遮屏（忽略长按重复；文本焦点时
  交给编辑器）；`K` 切换 S11 当前页书签（W2 标题栏书签按钮等价；书签面板
  行跳转/删除走 `ToggleBookmarkAt`），`C` 为字幕预留、路由 `NONE`；`Esc`
  通用返回（W2 书签面板打开时先关面板；文本焦点下也优先）。19 条
  `KeyRoute` 由 `SlideKeyRouterTest` 冻结。
- S13 首页与回首页：W1 DECK 顶栏 Home 按钮分发 `GoHome`（phase→HOME，
  会话保留）；键桥 `deckActive` 门控四条翻页路由（Audience=DECK 相位、
  Presenter=deck 非空、Settings 恒 false），首页焦点在书架行/按钮时
  Space/Enter 交给控件、翻页路由不消费；书架行 `Enter`→`OpenDeck(id)`，
  Trash→`DeleteDeck(id)` 打开全局确认宿主，确认/取消走 `Confirm`/
  `CancelConfirm`，`Esc` 经 `handleBack` 确认优先链取消。相对时间桶由
  `SlideTimeFormat.formatRelative` 纯 JVM 计算并由 `RelativeTimeFormatTest`
  固定时钟锁定。
- 手柄射线经 `ControllerRayMapping` 用 `LayoutCoordinates.localPositionOf`
  逆映射到画布归一化坐标（含 inset 补偿）；纯数学 `PointerMath` 覆盖
  四角/中心/越界/null 射线。
- 激光：三色 `#12B5AC`（默认品牌青）/`#D24B5E`（暖红）/`#B97E1F`（琥珀）；
  12 dp 柔光晕 + 2 dp 实芯；瞄准 40% 强度、按住全亮；释放后保留位置并在
  3000 ms 内线性淡出，系统「减少动效」时静止。
- 聚光灯：半径为画布宽的 **8%–25%（默认 14%，步长 1%）**；EvenOdd 挖空的
  浅白玻璃（`#F4F6FA` 系）压暗圈外、圈内全亮加 1 dp 光环；全帧无纯黑通道
  （截图像素门 `nearBlackFraction < 0.01`）。
- 触觉四档 cue：翻页 32/220/12 ms、激光锁定 40/180/18 ms、超时
  60/120/24 ms、导入完成 32/220/14 ms；受设置开关门控，平台不可用或抛异常
  时静默 no-op；不使用 `Vibrator`、不申请权限。
- 所有可点目标经 `slideHitTarget` 保证 ≥ 60 dp；按钮/开关有 `Role` 与
  `contentDescription`；三档字号经 `LocalDensity` 全局生效。

## 5. 架构与工程事实

- 技术栈：Kotlin 2.1.20、Gradle 8.13 wrapper、AGP 8.13.2、JDK 21
  （Temurin）、compile/target SDK 35、minSdk 32、仅 `arm64-v8a`、
  16 KB 页对齐、`useLegacyPackaging=false`；PICO Spatial BOM 6.3.4
  （`pico.spatial.use_experimental_api=1`）。
- 分层：`domain/` 纯 Kotlin（无 Android import，`DomainPurityTest` 扫描）；
  `state/`（`SlideController`、intent/reduce、stores、cache ledger、
  debouncer、`FakeClock`）；`import/`、`render/`（PDF 单线程 executor、
  `PdfDocument`/`PdfRenderer` 仅在 Android 侧）；`data/` 原子 JSON；
  `ui/` Compose 界面与令牌；`platform/` Activity/容器/启动；
  `i18n/` 双语键表；`spatial/` 触觉桥。
- 持久化：`JsonAtomicStore` 写临时文件 + fsync + 原子 rename，保留 `.bak`；
  主文件损坏回退备份，主备皆坏隔离为 `.corrupt-<epoch>` 并以空数据启动；
  备注 500 ms 防抖 + 定时 flush + `onStop` 强制落盘。
- 位图缓存：页缓存 **48 MiB**、缩略图 **16 MiB** 字节预算 LRU（按
  `allocationByteCount` 计），in-use 不回收；竖版页面渲染宽封顶 **1440 px**，
  16:9 页宽上限 1920；缩略图 RGB_565；`PageCacheTest` 断言预算与驱逐。
- 权限/清单：Manifest 无任何 `<uses-permission>`；仅 `uses-feature
  android.hardware.vr.headtracking required=false` 与 PICO 元数据；
  `allowBackup=false`；R1001 `icon.3d.list`/`icon.sdf.list` 数组齐备。
- 包体：release 未签名 APK 约 24.6 MiB（< 100 MiB 门禁），zipalign
  `-P 16` 通过，唯一 `.so` 为 arm64-v8a 且 PT_LOAD p_align ≥ 0x4000。

## 6. 数据与隐私（与 `PRIVACY.md` / 应用内 `assets/legal/privacy.md` 同口径）

所有用户数据只在 `filesDir/slidespace/`：`decks/<sha256>.pdf` 规范副本，
`notes/`、`bookmarks/`、`resume/`、`dwell/`、`decks-index.json` 等原子 JSON。
无网络请求、无账号、无分析/广告/崩溃 SDK；原始文件永不修改或删除；
「设置 → 清除全部数据」二次确认后清空私有根并重建五个空目录。发布主体
Boulea7（GitHub author），反馈与隐私 URL 均为
`https://github.com/Boulea7/slidespace-xr` 下的 Issues 与 `blob/main/PRIVACY.md`。

## 7. 视觉与商店物料（全部原创/自有渲染）

- 令牌：纯白液态玻璃（Paper1 `#F8FCFC` → Paper0 冷白）、品牌深青墨
  `#0B534D`（主按钮/选中态白字）、`#0B6E69`、激光青 `#12B5AC`、
  语义红 `#A83346/#D24B5E`、琥珀 `#8A5A12/#B97E1F`、成功绿 `#3F7A5B`；
  分隔线用浅色 hairline；白色玻璃面纱半透明，**全工程无近黑填充**
  （`Ink1 #172A28` 仅作文字色；截图近黑像素门 <1%）。
- R1001 三层 1024 PNG（`drawable-nodpi/` 正本 + `drawable/` 镜像）+
  三套 SDF 灰度掩码 + 192 px `mipmap-xxxhdpi/ic_spatial_launcher.png`；
  官方 starter `tools/make_icon.py --check` 结果 `FAIL=0 WARN=0`
  （layer_0 内切圆 alpha=255；前标对卡片四边最小留白 15.0% ≥ 12%）。
- `store/`：`icon-1024.png/.jpg`、`poster-2560x1440.jpg`、
  `square-poster-1024.jpg`、`detail-1..5.jpg`（均精确尺寸/体积过检），
  `store/screens/` 60 张 PNG（56 张 `real-*.png` Roborazzi 真实内层树帧，含
  S10 白纱成对帧 `real-window-audience-veil-zh.png` /
  `real-audience-veil-risk-zh.png`、S11 书签帧
  `real-leaf-bookmark-panel-zh/en.png` /
  `real-window-presenter-bookmarks-zh.png`、S13 书架帧
  `real-audience-home-library-zh/en.png` /
  `real-audience-delete-deck-confirm-zh.png` /
  `real-confirm-delete-deck-zh.png`，+ 4 张 WP1 `shell-*.png`）。物料由
  `tools/make_app_icons.py` 与 `tools/make_store_assets.py`（Pillow 矢量/合成）
  生成，`tools/check_assets.py` 台账 22/22 一致并与 `ASSET_CREDITS.md` 一一对应。

## 8. 测试与验证证据（2026-12-04 基线；2026-12-05 S10/S11/S13 增量复跑）

- `./gradlew --offline testDebugUnitTest assembleDebug assembleRelease
  assembleDebugAndroidTest`：**271 个 JVM 测试、51 个测试类，
  0 failures / 0 errors / 0 skipped**（2026-12-05 S13 增量后实测；S11 后为
  258 个 / 49 类；2026-12-04 P0 基线为 243 个 / 46 类，Spec A 真实样片
  夹具艺术测试 +3，S10 白纱 +5，S11 书签 +7：路由 1、控制器 2、焦点守卫 1、
  窗口帧 1、书签面板类 2；S13 +13：`RelativeTimeFormatTest` 新类 6、
  `HomeLibraryScreenshotTest` 新类 3、控制器 GoHome 2、S13 接线守卫 1、
  DeleteDeck 确认卡帧 1，新增 2 个测试类）；debug/release/androidTest
  四个 Gradle 任务全部成功，release 未签名 APK 约 24.6 MiB。覆盖纯内核、
  存储、导入、缓存、控制器、键位、相对时间、i18n parity、Manifest 契约、
  法律资产、空间触觉，以及 17 个 Roborazzi/Robolectric 截图测试类（含 15
  激光角点×三色像素断言、聚光 ρ=0.14/0.25 像素门、双语窗口/叶子树、11 页
  真实样片艺术像素门、S10 白纱成对帧、S11 书签面板/窗口/角标帧与 S13
  书架/删除确认四帧，新帧 nearBlack 均为 0）。
- `SoakSimulationTest`：固定双种子、`FakeClock` 每 tick 1000 ms、2700 tick
  （45 模拟分钟），驱动生产 `SlideController` + 真实 stores + 确定性导入夹具；
  双跑归一化动作日志 SHA-256 与计数一致；断言翻页 ≥240、指针移动 ≥200、
  备注 ≥40、书签 ≥20、W2 开关 ≥30、语言切换 ≥9、9 次存档往返、
  tick 900/1800/2400 三次 force-stop 重建、`.bak` 恢复与双坏隔离、
  48/16 MiB 缓存账本恒不超、最终 ClearAll 归零。
- `assembleDebugAndroidTest` 编译通过（`SamplePdfBuilder` 确定性校验等
  instrumented 测试在真机/模拟器执行，本机不跑 adb）。
- `node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .`
  扫描 148 文件（含 S10 `BlankVeil.kt`、S11 `BookmarkPanel.kt` 与
  S13 `RecentDeckShelf.kt` 等新增 Compose 源）：**0 errors / 0 warnings**。
- `python3 -I tools/vibelab_check.py .`（仓内 vendored 检查器，规则与
  Vibe Lab starter 一致；用 starter 检出的 `tools/vibelab_check.py <repo>`
  复跑结果相同）：
  **PASS 25 · WARN 1（gitignored `local.properties`，符合预期）· FAIL 0**；
  `tools/check_assets.py`、
  `python3 -I -m unittest discover -s tools`（53 测试，1 跳过）同样通过。
- CI（`.github/workflows/ci.yml`）在 ubuntu-24.04 + JDK21 跑四门 Gradle
  任务、spatial-lint、Python 工具测试、vibelab/资产台账、IP/泄漏/许可门禁与
  双花括号占位符扫描。

## 9. 已验证 vs 待真机（诚实边界）

**已在本机/CI 证据中验证**：全部 JVM 逻辑与真实 Compose 内层树渲染
（Robolectric NATIVE graphics + Roborazzi，非手绘 mock）、构建与对齐、
清单/权限/图标/物料规格、静态 lint 与台账、确定性 45 分钟浸泡模拟。

**尚未验证、由机主在 PICO Space Pro 上执行**（清单见
`docs/SOAK_CHECKLIST.md` 与 `docs/soak-slidespace-template.md`）：
真机凝视/捏合与手柄射线的实际手感、SAF 各提供者行为、`PdfRenderer` 对复杂
PDF 的 p50/p95 耗时与内存/热/帧率、30 分钟 R1–R6 六轮真机 soak
（0 崩溃/0 ANR 门槛）、真机截图/录屏替换商店帧、Vibe Lab 提交与签名。
仓库不含任何真机 soak 报告；`vibelab.yaml` 与 README 均不声称这些已完成。

## 10. 构建与运行

```sh
export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew --offline testDebugUnitTest assembleRelease   # 本机验收命令
./gradlew --offline :app:recordStoreScreens              # 重生成 store/screens
node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .
python3 -I tools/check_assets.py
```

`local.properties`（git-ignored）只需 `sdk.dir=<Android SDK>`。PICO Spatial
SDK 工件从配置的 Google/Maven Central/Portal 与 PICO Maven 镜像解析；
离线缓存齐备时 `--offline` 可复跑。

## 11. 许可与第三方

产品代码、原创 UI/矢量/品牌源、样片内容与 Pillow 管线均为 MIT
（Copyright (c) 2026 Boulea7）；复用自矩阵兄弟仓的 `SpatialHapticFeedback`
helper、vibelab checker、spatial-lint 与 shell 门禁保留原 MIT 声明，
清单见 `THIRD_PARTY_NOTICES.md` 与应用内「设置 → 关于 → 第三方许可」。
PICO Spatial SDK 6.3.4 为专有平台依赖（构建期拉取 AAR，不随仓分发二进制）；
JUnit/Roborazzi/Robolectric 仅测试依赖。无 GPL/AGPL 代码或第三方美术/字体
打包进 APK（营销脚本仅在作者机调用系统字体，不入库）。

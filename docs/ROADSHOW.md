# 空间课件 SlideSpace — 3 分钟路演套件（ROADSHOW）

> 适用：PICO Space Program 北京决赛路演 / Vibe Lab 评审。所有演示动作都有
> 已在代码与测试中确认的路径；标注「真机」的环节需机主在 Space Pro 上按
> `docs/SOAK_CHECKLIST.md` 彩排，未做真机验收前，现场以**蓝牙键盘 + 真实
> Compose 渲染帧/录屏**兜底，不把 JVM 渲染说成设备截图。

## 1. 三分钟故事板（0:00–3:00 脚本表）

| 时间 | 节拍 | 画面 / 操作 | 口播要点（中文） | 证据 / 兜底 |
| --- | --- | --- | --- | --- |
| 0:00–0:20 | 钩子：痛点与一句话 | 展示 `store/poster-2560x1440.jpg` 或真机 W1 首页（S13 书架态 `store/detail-1.jpg` / 空态 `real-audience-home-zh.png`） | 「老师讲 PPT/PDF 课件时，一只手翻页、一只手看备注，投影和讲稿只能来回切。SlideSpace 把课件投在 PICO 空间里：**观众窗**给全场看纯白 16:9 画布，**演讲者窗**只给你看备注、计时和缩略图；最近课件在首页书架一键续播。」 | `store/detail-1.jpg`（S13 书架首页）；首页空态帧 `real-audience-home-zh.png`；书架帧 `real-audience-home-library-zh.png` |
| 0:20–0:50 | 打开课件：零权限离线 | 真机/录屏：首页点「打开原创样片《10 分钟学会空间课件》」（或键盘 `Tab`+`Enter`）；展示飞行模式说明 | 「内置 11 页原创双语样片，代码在本机用 PDF 原语生成；也可以用系统文件选择器打开自己的 PDF。导入即复制进私有目录、按 SHA-256 去重。Manifest **零权限、无 INTERNET**，飞行模式走完全流程。」 | `SampleDeckContentTest` 锁 11 页与内容哈希；`ManifestContractTest`；`PRIVACY.md`；`detail-1.jpg` |
| 0:50–1:30 | W1 观众窗：四通道等价翻页 | W1 画布连翻：键盘 `→/Space` 连翻 5 页、`Home/End` 跳首末；手柄射线点右热区+扳机；（真机）注视热区捏合 | 「翻页有四条等价通道：注视捏合、手柄射线扳机、触屏、物理键盘——它们分发同一个 intent、同一个纯 Kotlin 状态机。连翻 100 页页码单调，W1/W2 永远一致。按钮热区 ≥60dp。」 | `SlideKeyRouterTest`(15)、`SlideControllerTest`(30)、`PointerMathTest`(11)；键位表 `docs/KEY_MAPPING.md`；`detail-2.jpg` |
| 1:30–2:05 | 激光与聚光：把注意力带到一页 | 切激光工具：键盘按住 `L`+方向键移动（Shift 粗调），或手柄按住扳机拖动；切三色；开聚光（`O`/工具按钮）拖半径 | 「激光三色是品牌青、暖红、琥珀，12dp 柔光晕加 2dp 实芯，松手 3 秒淡出；聚光灯半径 8%–25% 可调，圈外用浅白玻璃压暗——**全程没有黑纱、没有黑边**。这些颜色和 15 个角点帧有像素级测试锁定。」 | `LaserCanvasScreenshotTest`（5 位置×3 色）、`SpotlightCanvasScreenshotTest`（ρ=0.14/0.25）；`detail-4.jpg`；`real-laser-*.png` |
| 2:05–2:35 | W2 演讲者窗：备注、计时、缩略图 | 按 `P` 开 W2；在备注编辑器输入几行（或展示已保存备注）；指计时卡 00:42/目标 60s；点缩略图第 5 页跳转；演示超时变色帧 | 「按 P 呼出第二窗口：当前页、下一页预览、多行备注（停笔 500ms 自动原子落盘，Ctrl+S 立即存，force-stop 不丢）、单页 dwell 计时，超时变红并显示『已超时 N 秒』加触觉节拍；底部 11 页缩略图条可跳转。关 W2 不影响放映。」 | `PresenterLeafScreenshotTest`、`NotesStoreTest`(7)、`DwellTimerTest`(7)、`TimerCardScreenshotTest`、`detail-3.jpg`；超时帧 `real-leaf-timer-overtime-zh.png` |
| 2:35–2:47 | **S11 书签：K 标记 → 列表 → 跳页/删除** | W2 中按 `K` 给当前页加书签（标题栏书签按钮变 BrandInk 选中白 glyph）；点标题栏书签列表按钮（右上角计数角标 3）→ 380dp 玻璃面板列出第 2/5/8 页三行；点某行跳转到该页并关面板；点行尾 Trash 删除；缩略图第 2/5/8 页右上角 BrandInk 圆底书签角标；面板开时按 `Esc` 只关面板 | 「书签后端是原子 JSON，打开课件自动加载；`K` 和标题栏按钮都切当前页，面板里可以给任意页增删——越界忽略、每次改动落盘，当前页码不会被面板操作带走。列表行整行 ≥60dp 可聚焦跳转，删除按钮有独立无障碍描述；缩略图角标是 20dp 品牌墨圆 + 12dp 白书签，不遮页码。Esc 先关面板再走返回链。」 | `BookmarkPanelScreenshotTest`（`real-leaf-bookmark-panel-zh/en.png` 840×1120）、`WindowInnerScreenshotTest.presenterBookmarkPanelChinese`（`real-window-presenter-bookmarks-zh.png` 2000×1520）、`ThumbnailStripScreenshotTest`（`real-thumb-strip-zh.png`）、`SlideControllerTest.toggleBookmarkAtChangesArbitraryPageAndPersists`、`SlideKeyRouterTest.kKeyTogglesBookmarkRoute`、`InteractionFocusGuardTest.s11BookmarkSurfaceIsWired…`；`docs/KEY_MAPPING.md` K 行 |
| 2:47–2:54 | **S13 最近书架：回首页 → 最近重开 → 删除确认** | W1 放映顶栏点左上角原创 Home 按钮 → 回到「选择最近的课件继续」书架（后台课件会话不关闭）；展示三行书架：样片 11 页·6 分钟前、评审 PDF 24 页·3 小时前、路演 PDF 18 页·2 天前；`Tab` 到第二行 `Enter` 重开同一课件（会话/页码/书签保留）；点行尾 Trash → 居中确认卡（冷 10% 品牌墨 scrim，课件名出现两次）→「取消」或红色「确认」删除（只删应用内副本与数据，设备原文件不动）；首页按 `→` 不翻后台课件 | 「bootstrap 就把书架数据按最近打开排序，本包补齐用户面：GoHome 只切相位，deck、页码、书签和渲染器全保留；键桥用 deckActive 门控四条翻页路由，在首页不消费。书架行是 ≥60dp 整行按钮，时间是纯 JVM 相对分桶（刚刚/分钟/小时/天/日期）。删除走统一确认宿主，ClearAllData 和 DeleteDeck 共用一张卡，Esc 先取消确认。」 | `HomeLibraryScreenshotTest`（`real-audience-home-library-zh/en.png` 2560×1440、`real-audience-delete-deck-confirm-zh.png`）、`ConfirmCardScreenshotTest.realConfirmDeleteDeckChinese`（`real-confirm-delete-deck-zh.png` 1120×920）、`RelativeTimeFormatTest`(6)、`SlideControllerTest.goHomeReturnsToHomePhaseButKeepsDeckSession`/`goHomeFromHomeIsHarmless`、`InteractionFocusGuardTest.s13RecentLibraryHomeGoHomeAndDeleteConfirmAreWired`；`detail-1.jpg`；`docs/KEY_MAPPING.md` S13 节 |
| 2:54–2:57 | **S10 白纱遮屏：一键遮罩 + 强光风险确认** | 按 `B`（或点控制条聚光灯后的白纱按钮）→ 全屏纯白纱、底层文字洗到不可读；白纱中按 `→` 连翻，页码仍单调前进；首次弹出居中风险卡，点「知道了，不再提示」；再按 `B` 恢复，重开只见下方提示胶囊 | 「白纱是纯白液态玻璃遮罩，不是黑幕：`#D1FFFFFF` 白层加左上软渐变和 1dp 品牌光边；首次使用提示暗光下高亮可能刺眼，确认一次后持久化（schemaVersion 不变、旧配置默认 false）。遮罩层不挂任何点击/指针事件，事件穿透到两侧翻页热区——**遮屏也能翻页**。`B` 与按钮、手柄等价；`C` 留给字幕。」 | `BlankVeilScreenshotTest`（`real-window-audience-veil-zh.png` 已确认 2560×1440、`real-audience-veil-risk-zh.png` 风险卡，近黑 <1% 像素门）、`SlideControllerTest.flipWhileVeilActiveStillAdvancesAndRenders`、`SlideKeyRouterTest.bKeyRoutesToToggleBlankVeilAndKKeyTogglesBookmarkWhileCStaysNone`、`SettingsStoreTest`(7)；`docs/KEY_MAPPING.md` B 行 |
| 2:57–2:59 | 设置与双语 | 开设置（`S` 或齿轮）；语言切 English，两个窗口即时重组；展示零权限/法律行 | 「380dp 设置子窗：中英一键切换、三档字号、高对比玻璃、减少动效、触觉开关、激光色与聚光半径、白纱风险确认、清除全部数据二次确认；MIT 许可、隐私政策、第三方声明都随包。」 | `I18nParityTest`(3)、`SettingsScreenshotTest`(3)、`LegalAssetsTest`(4)；`detail-5.jpg`（zh/en 成对） |
| 2:59–3:00 | 收尾：工程证据与诚实边界 | 切到仓库 README/CI 或测试输出 | 「271 个 JVM 测试全绿（51 个测试类）、45 分钟确定性浸泡双跑哈希一致、spatial-lint 148 文件 0 错误、Vibe Lab 检查 0 FAIL、R1001 三层图标过官方校验、MIT 开源。真机 30 分钟 soak 清单已备好，由我在 Space Pro 上执行并归档。谢谢。」 | 本文件第 3 节映射；`docs/SOAK_CHECKLIST.md`；`vibelab.yaml` |

## 2. 演示前准备与运行手册

### 2.1 彩排时完成（不上台操作）

1. 真机路线（首选，需机主）：按 `docs/SOAK_CHECKLIST.md` 完成 R1–R6 至少一轮；
   确认 release/debug APK 可安装（Agent 不执行 adb）；准备飞行模式开关。
2. 键盘兜底路线（必做）：一台装了 JDK21+Android SDK 的 Mac，仓库已离线构建过；
   外接蓝牙/USB 键盘；提前跑通 `./gradlew --offline testDebugUnitTest`。
3. 视觉兜底物料：离线打开 `store/detail-1..5.jpg` 与 `store/poster-2560x1440.jpg`
   （全部是真实 Compose 内层树渲染合成，非 AI 概念图）；准备
   `store/screens/real-window-audience-zh.png`、`real-window-presenter-zh.png`、
   `real-leaf-settings-zh/en.png` 全屏查看；S10 白纱用
   `real-window-audience-veil-zh.png`（已确认提示胶囊）与
   `real-audience-veil-risk-zh.png`（首次风险卡）兜底；S11 书签用
   `real-window-presenter-bookmarks-zh.png`（面板三行）、
   `real-leaf-bookmark-panel-zh/en.png`（双语 leaf）与
   `real-thumb-strip-zh.png`（角标）兜底；S13 书架用
   `real-audience-home-library-zh/en.png`（三行书架 2560×1440）、
   `real-audience-delete-deck-confirm-zh.png`（W1 确认宿主）与
   `real-confirm-delete-deck-zh.png`（leaf 确认卡 1120×920）兜底；
   `detail-1.jpg` 已是 S13 书架首页合成图。
4. 若现场有 Space Pro：提前把 W1/W2 摆到舒适位置，确认手柄电量与射线；
   把系统字号/亮度调好；关闭无关通知。

### 2.2 正式演示主路径（键盘兜底，代码已确认）

1. 启动应用 → W1 首页（空库态有「打开 PDF 课件」深青主按钮与原创样片卡）。
2. `Tab` 到样片卡 → `Enter` 打开 11 页原创样片（走同一 PDF 渲染管线）。
3. `→`/`Space` 翻页；`Home`/`End`；按住 `L` + 方向键移动激光，松开；
   `O` 切换激光工具；在设置里调聚光半径（或用已渲染的聚光帧展示）。
4. 按 `B` 开 S10 白纱：首次看居中强光风险卡 → 点「知道了，不再提示」
   （或直接用已确认的 `real-window-audience-veil-zh.png`）；白纱中按
   `→` 翻页，验证页码仍前进、白纱不挡事件；再按 `B` 恢复，重开只见下方
   提示胶囊。
5. `P` 开 W2 → `Tab` 进备注输入文字 → `Ctrl+S`（看到「已保存 · 时间」）；
   `T` 暂停计时、`R` 重置；`Tab` 到缩略图条，方向键移焦 + `Enter` 跳转。
6. S11 书签节拍：在 W2 按 `K` 标记当前页（标题栏书签按钮变为 BrandInk 实底
   白 glyph）；点标题栏书签列表按钮（右上角计数角标）打开「书签列表」面板；
   点某一行跳到该页并自动关面板；点行尾 Trash 删除；观察缩略图对应页右上角
   品牌墨圆书签角标；面板打开时按 `Esc` 只关面板、不退出 W2。
7. S13 书架节拍：在 W1 放映顶栏点左上角 Home 按钮（或展示
   `real-audience-home-library-zh.png`）回到最近课件书架；指三行的页数与
   相对时间（6 分钟前 / 3 小时前 / 2 天前）；`Tab` 到评审稿行 `Enter`
   重开；点行尾 Trash 展示删除确认卡（课件名两次、冷 scrim、取消/红色确认），
   现场选「取消」不真删；说明 GoHome 保留会话且首页翻页键被门控。
8. `S` 开设置 → `Tab` 到语言 English → `Enter`，观察两窗文案即时变英文；
   `Esc` 关闭。
9. 全程可切飞行模式；最后展示仓库与 `PRIVACY.md`。

### 2.3 输入兜底矩阵（与 `docs/KEY_MAPPING.md` 一致）

| 动作 | 凝视/捏合 | 手柄 | 键盘 |
| --- | --- | --- | --- |
| 翻页 | 画布左右热区捏合 | 射线点热区/扳机、摇杆 | `←/→`、`PageUp/PageDown`、`Space` |
| 首/末页 | 控制条首末按钮 | 射线+扳机 | `Home`/`End` |
| 开关 W2 | W1 顶栏窗口按钮 | 射线+扳机 | `P`（W2 焦点时 `Esc` 关） |
| 设置/语言 | 齿轮/中-EN 按钮 | 射线+扳机 | `S`；语言 `Tab`+`Enter`；`Esc` |
| 备注保存 | 编辑器捏合唤起 IME | 射线点编辑器 | 直接输入；`Ctrl/Cmd+S` |
| 计时 | 计时卡按钮 | 射线+扳机 | `T` 暂停、`R` 重置 |
| 激光移动 | 注视落点+捏合按住 | 射线瞄准、按住扳机 | 按住 `L` + 方向键（Shift 大步） |
| 聚光 | 工具按钮+注视移动 | 射线移动；设置滑块 | `O` 切换；方向键移动 |
| S10 白纱遮屏 | 控制条白纱按钮（选中 BrandInk 实底） | 射线点白纱按钮 | `B` 开关（长按重复抑制；文本焦点时归编辑器）；首次风险卡确认后持久化 |
| S11 书签 | W2 标题栏书签按钮（当前页选中 BrandInk 实底）；书签列表面板行/删除按钮 | 射线点标题栏按钮与面板行 | `K` 切当前页书签；面板内 `Tab`+`Enter` 跳页/删除；`Esc` 先关面板 |
| S13 书架/回首页/删除 | W1 顶栏 Home 按钮；书架整行（打开）与行尾 Trash（删除）；全局确认卡 Cancel/Confirm | 射线点 Home、书架行、Trash 与确认按钮 | Home 按钮无物理键（GoHome）；书架 `Tab`/方向键 + `Enter` 打开，Trash 独立聚焦；确认卡 `Esc` 取消；首页时 `←/→/Home/End` 被 deckActive 门控不翻后台课件 |

## 3. 官方评分项 → 代码证据映射（只列已存在的东西）

评分口径：创新 25 / 界面视觉 15 / 交互体验 15（多窗口是基本要求）/
功能设计 25 / 完成度 10 / 路演 10；准入门槛为连续 30 分钟无崩溃/卡死/数据丢失。

| 评分项 | SlideSpace 的真实证据（文件 / 测试 / 物料） | 现场展示点 |
| --- | --- | --- |
| **创新（25）** | ① 「双窗分工」的空间演讲闭环：W1 观众 16:9 白画布与 W2 演讲台同状态流（`ui/SlideRoot.kt`、`ui/presenter/PresenterScreen.kt`），不是把手机 PDF 投屏。② 四通道等价意图架构：纯 Kotlin `SlideController` + 封闭 intent，凝视/手柄/键盘/指针同路（`app/input/SlideKeyRouter.kt`、`ui/audience/ControllerRayMapping.kt`、`domain/PointerMath.kt`）。③ 激光/聚光空间注意力工具：三色像素门 + EvenOdd 浅白玻璃聚光（`LaserCanvas.kt`、`SpotlightCanvas.kt`）。④ 零权限全离线 + SHA-256 私有库 + 原子 JSON 损坏恢复。⑤ 确定性 45 分钟双种子浸泡（`SoakSimulationTest`）。 | 节拍 1–4；尤其双窗同页同步、激光落点、键盘兜底 |
| **界面视觉（15）** | 纯白液态玻璃令牌体系 `tokens/SlideTokens.kt`（Paper1 `#F8FCFC`、品牌深青墨 `#0B534D` 白字主按钮、浅 hairline 分隔、半透白玻璃）；`slideGlassSurface`/`slideHitTarget` 统一材质与 ≥60dp 目标；原创 `SlideIcons` ImageVector；R1001 三层立体图标过官方 `make_icon --check` FAIL=0；5 张 2560×1440 详情图与海报全部由真实 Roborazzi 帧合成、逐张人工读图无裁切/黑边；截图近黑像素门 <1%。 | 真机/帧的白玻璃质感、无黑边；`store/detail-1..5.jpg`；图标 |
| **交互体验（15）** | 至少两个窗口（W1+W2）加 380dp 设置子窗；每动作键盘/手柄兜底（`KEY_MAPPING.md` + `SlideKeyRouterTest` 覆盖重复事件/文本焦点让位；S10 白纱 `B` 已接通、S11 书签 `K` + W2 面板/角标已接通、S13 书架/GoHome/删除确认已接通且翻页路由有 deckActive 门控、`C` 仍预留 NONE）；手柄射线逆映射有 `ControllerRayMappingTest`；四档触觉 cue 且可关、静默降级（`SlideSpatialHapticsTest`、`HapticPortTest`）；三档字号、高对比玻璃、减少动效；双语即时切换不重建 Activity；S10 白纱覆盖层指针透传，遮屏中翻页热区照常工作（`BlankVeilScreenshotTest`、`SlideControllerTest.flipWhileVeilActiveStillAdvancesAndRenders`）；S11 书签面板行 ≥60dp、整行跳转 + 独立删除与双语 contentDescription（`BookmarkPanelScreenshotTest`、`InteractionFocusGuardTest.s11BookmarkSurfaceIsWired…`）；S13 书架整行 ≥60dp、相对时间纯 JVM 分桶、DeleteDeck 确认宿主双语（`HomeLibraryScreenshotTest`、`RelativeTimeFormatTest`、`ConfirmCardScreenshotTest`、`InteractionFocusGuardTest.s13…`）。 | 节拍 2–6 的键盘全流程；S10 按 B 遮屏/翻页/风险确认；S11 按 K → 面板 → 跳页/删除；S13 点 Home → 书架 → 重开/删除确认；手柄/凝视真机环节（若已彩排） |
| **功能设计（25）** | P0 十二项全交付：PDF SAF/分享导入与哈希去重（`DeckImporterTest` 9 例）、W1 翻页/热区/续播卡、W2 备注防抖落盘（`.bak`/`.corrupt`）、dwell 计时与超时、激光/聚光、缩略图跳转与 48/16MB 字节缓存（`PageCacheTest`、`RenderWidthPolicyTest`）、续播、设置全项、zh/en parity、11 页原创样片。错误分级内联（损坏 PDF/单页失败/存储不可写）不崩。 | 节拍 2、4、5；可应要求跑测试或看代码 |
| **完成度（10）** | 本机复跑 `testDebugUnitTest assembleRelease`：**271 JVM 测试（51 类）0 失败**（S11 后 258/49；S13 +13：相对时间 6、书架帧 3、GoHome 控制器 2、S13 接线守卫 1、DeleteDeck 卡帧 1，新增 2 个测试类；P0 基线 243/46 + Spec A 真实样片艺术测试 3 + S10 白纱 5 + S11 书签 7）；CI 四 Gradle 任务 + spatial-lint（148 文件 0/0）+ Python 工具 53 测试（1 跳过）+ vibelab checker（starter 与 vendored 均 PASS 25/WARN 1 gitignored local.properties/FAIL 0）+ 资产台账 22/22、`store/screens/` 56 张 real 帧 + IP/泄漏/许可门禁；APK 约 24.6MiB、arm64-v8a、16KB 对齐、zipalign 通过；MIT LICENSE、`THIRD_PARTY_NOTICES.md`、`PRIVACY.md`（zh+en）、应用内法律三件套齐全。诚实列出真机 soak/PPTX/P1 剩余三项未完成项（S02/S15/S17）；S10 白纱、S11 书签与 S13 最近书架/GoHome/删除确认已交付。 | 展示测试数与 CI；现场按 B 演示 S10、按 K 演示 S11、点 Home 演示 S13 书架与删除确认；主动说明验证边界 |
| **路演（10）** | 本套件：3 分钟脚本表（第 1 节）、准备与运行手册（第 2 节）、评分映射（本节）、10 问 10 答（第 4 节）、现场可展示清单（第 5 节）；README 中英双语含构建/测试/验证状态；`docs/SOAK_CHECKLIST.md` 含 30 分钟协议与风险→代码表。 | 按表走场；兜底路径提前彩排 |

## 4. 十个评委问题与诚实回答

**Q1：商店截图是真机拍的吗？应用在 Space Pro 上跑过吗？**
商店 `store/screens/real-*.png` 是 Roborazzi + Robolectric 在 JVM 上渲染的
**真实 Compose 界面树**，喂的是生产控制器状态与确定性样例数据，不是手绘
mock；`store/detail-*.jpg` 是把这些真实帧用 Pillow 加标题/卡片合成的。
工程是完整 Kotlin + PICO Spatial SDK 6.3.4，`assembleRelease` 可构建、
APK 已过对齐与 16KB 检查。但截至本次交付，真机佩戴、凝视/捏合手感与
30 分钟 soak 由机主按 `docs/SOAK_CHECKLIST.md` 执行，仓库里没有真机报告，
我们不把 JVM 验证说成真机验证。

**Q2：为什么是 PDF 课件，不支持 PPTX？**
这是刻意的切片取舍：P0 把「PDF 确定性渲染 + 双窗演讲闭环」做深做稳——
Android 系统 `PdfRenderer` 无需第三方原生库、无许可风险、离线可用；
PPTX 解析（如 POI-Android）的体积、方法数与保真度未验证，强行塞入会威胁
30 分钟稳定性门槛。README 明确指引老师用 PowerPoint/WPS/Keynote「导出为
PDF」后导入；宿主端 LibreOffice 转换列为二期评估，绝不把外部进程捆绑进 APK。
P1 线的图片多选/文件夹导入（S02）已在 SPEC 排期，P0 包连入口都不注册，
不留死按钮。

**Q3：多窗口怎么保证两个窗口状态一致？会不会关了演讲窗就退出？**
三个表面（W1、W2、设置子窗）collect 同一个进程级 `SlideController` 的
单一 `StateFlow`，所有操作走封闭 `SlideIntent` 经纯 `reduce` 产生新状态；
W2 的当前页、备注、计时、缩略条与 W1 画布在同一次重组里更新。关闭 W2
只把 `presenterOpen` 置 false，控制器、PDF 单线程渲染器、位图缓存与 W1
全部存活；`P` 反复开关 30 次的窗口/Activity 数恒定是真机 R4 检查项，
JVM 侧有 `SoakSimulationTest` 的 ≥30 次 W2 周期断言。

**Q4：零权限、无 INTERNET 是真的吗？PDF 从哪来？**
`AndroidManifest.xml` 没有任何 `<uses-permission>`（有一个
`uses-feature vr.headtracking required=false`，不是权限），合并清单无
`INTERNET`；`ManifestContractTest` 源码级锁定。PDF 经系统 SAF 选择器或
VIEW/SEND 分享获得**一次性/系统中介**的只读访问，导入时立即复制到
`filesDir/slidespace/decks/<sha256>.pdf`，之后不再访问原 URI；重复导入同字节
命中同一副本。应用没有网络代码、账号、统计或崩溃 SDK，隐私口径在
`PRIVACY.md`（中英）与应用内隐私资产中一致，`LegalAssetsTest` 锁定发布者、
Issues/隐私 URL 与 `INTERNET` 声明。

**Q5：激光和聚光灯在空间里怎么定位？为什么不用黑色遮罩？**
手柄射线经 `ControllerRayMapping` 把槽位像素用 `LayoutCoordinates` 逆映射到
画布归一化坐标；纯数学 `PointerMath` 处理射线求交与四角/中心/越界。
激光是三色矢量 Canvas（颜色值与 `SlideTokens` 一致，15 个角点×三色帧做
像素断言）；聚光灯用 EvenOdd 路径挖空圆，圈外叠 alpha 受控的浅白玻璃
（`#F4F6FA` 系）压暗，而不是黑色半透明层——视觉规则要求纯白液态玻璃、
无黑边、有打光，截图像素门断言近黑占比 <1%、全帧无纯黑通道。

**Q6：备注和数据会不会丢？崩溃了怎么办？**
备注停笔 500ms 防抖写原子 JSON（临时文件 + fsync + rename），Ctrl+S 与
`onStop` 立即 flush，并保留 `.bak`；主文件损坏自动从备份恢复并在状态条
告知，主备都坏则隔离为 `.corrupt-<epoch>` 并以空数据启动，不崩溃。
`NotesStoreTest`/`JsonAtomicStoreTest` 覆盖这些路径；`SoakSimulationTest`
在 15/30/40 分钟做三次 force-stop 重建、一次主文件截断与一次双坏演练，
双跑动作日志哈希一致。

**Q7：45 分钟模拟浸泡和官方要求的 30 分钟真机 soak 是什么关系？**
`SoakSimulationTest` 是 JVM 上的确定性前置门禁：2700 个 1 秒 tick、双种子、
生产控制器+真实存储+确定性导入夹具，覆盖翻页/指针/备注/书签/窗口开关/语言
切换/损坏恢复/缓存预算，双跑哈希一致。它不能替代头显实测：真机的渲染耗时、
PSS/热/帧率、fd 泄漏、SAF 与空间容器行为需要按 `docs/SOAK_CHECKLIST.md`
的 R1–R6 六轮循环在 Space Pro 上采样 30 分钟，判据是 0 崩溃/0 ANR/无卡死、
PSS 稳态增长 <20%、热不节流、fd 回到基线；报告脱敏后存入 `docs/`。
我们如实把真机项列为待执行。

**Q8：双语是怎么做的？切换会重启应用吗？**
所有用户可见字符串在 `res/values/strings.xml`（英文默认）与
`res/values-zh-rCN/strings.xml`（简体中文）及 `values-en` 键表中，经
`SlideI18n` StateFlow 提供 `SlideCopy`；`I18nParityTest` 锁定 zh/en 键集合
与 `{n}`/`{s}` 占位符一致，另有源码守卫要求 main 源码无中文字面量
（中文都在键表）。设置切换只更新语言状态并重组两个窗口与法律页，
Activity `configChanges` 覆盖密度/布局等，不重建；双语 Roborazzi 帧成对。

**Q9：图标和商店素材是现成模板/第三方美术吗？**
全部原创：R1001 三层图标与 1024 商店图标由 `tools/make_app_icons.py` 用
Pillow 矢量原语绘制（白→冷灰渐变底、品牌青光池、纯白玻璃 16:9 卡、
青色激光点+双翻页箭头+聚光环），前标对卡片四边留白 ≥12%，官方
`make_icon.py --check` 输出 FAIL=0 WARN=0；五张详情图与海报由
`tools/make_store_assets.py` 把自有 Roborazzi 帧 contain-fit 进玻璃画框并
排版，CJK 换行做避头尾；`check_assets.py` 维护 22 项物料与
`ASSET_CREDITS.md` 的一一台账。无第三方图标包、字体打包或竞品素材。

**Q10：项目的工程质量和后续计划？**
51 个测试类 271 个 JVM 测试全绿（2026-12-05 S13 增量后实测；S11 后为
49 类 258 个），CI 跑测试/三个 APK 任务/spatial-lint（148 文件 0/0）/
Python 工具 53 测试/清单与资产门禁/IP 与泄漏扫描；提交均为无尾注 conventional
commits。后续 P1 剩余三项（图片文件夹导入 S02、三步引导 S15、字幕 S17）
已在 SPEC 排到 2027-02-01 全量线，每项都要过同一套测试与
soak 门禁；原 P1 六项中的 **S10 白纱遮屏、S11 书签用户面与 S13 最近库
首页/GoHome/删除确认宿主已在本轮交付**（S10：B 键 + 控制条按钮 + 首次
风险确认 + 两张像素门帧；S11：K 键 + W2 标题栏书签/列表面板 + 缩略图角标
+ 三张新像素门帧；S13：Home 按钮 + 最近课件书架 + 相对时间 + 全局删除
确认 + 四张新像素门帧，detail-1 切换为书架首页）。PPTX 转换、3D 爆炸、
云同步继续明确不做或仅评估。
仓库地址 `https://github.com/Boulea7/slidespace-xr`，欢迎 Issues。

## 5. 现场可展示清单（things to show live）

**真机/交互（彩排后）**

- [ ] 飞行模式下冷启动 → 首页空态与原创样片卡（`real-audience-home-zh.png` 同态）。
- [ ] SAF 选择一个真实 PDF（含一份竖版 A4）导入，观察复制与「第 N/总页」。
- [ ] W1 四通道翻页各 30 页：凝视捏合 / 手柄射线摇杆 / 键盘；连翻 100 页。
- [ ] 激光三色切换、按住点亮、松手淡出；聚光半径滑块 8%→25%。
- [ ] `P` 开 W2：备注输入与 Ctrl+S「已保存」、计时暂停/重置、超时变色、
      缩略图跳转；W2 开关 30 次窗口数恒定。
- [ ] 设置切 English 即时双语；字号三档；触觉开关。
- [ ] 按 `B`（或点控制条白纱按钮）开 S10 白纱：首次出居中风险卡 → 点
      「知道了，不再提示」→ 变为下方非交互提示胶囊；白纱中按 `→` 翻页仍
      推进、白纱不挡事件；控制条白纱按钮为 BrandInk 选中实底 + 白 glyph；
      再按 `B` 恢复；重启后确认状态已持久化（`veilRiskAcknowledged`）。
- [ ] S11 书签：W2 按 `K` 标记当前页（标题栏书签按钮 BrandInk 选中）；点
      书签列表按钮看计数角标与三行面板；行跳转关面板、Trash 删除；缩略图
      角标随集合变化；`Esc` 先关面板；重开课件书签从 `bookmarks/<sha>.json`
      恢复。
- [ ] S13 书架/回首页/删除：W1 顶栏点 Home 回到最近课件书架（会话保留）；
      三行页数与相对时间正确；`Tab`+`Enter` 重开；行尾 Trash 弹出 DeleteDeck
      确认卡（课件名两次、冷 scrim、Cancel/红色 Confirm），取消不删除；
      首页按翻页键不移动后台课件页码；English 语言下书架文案与 meta 不溢出。
- [ ] 设置 → 清除全部数据 → 二次确认 → 空库重建。

**无需头显即可展示（仓库内证据）**

- [ ] `store/poster-2560x1440.jpg`、`store/square-poster-1024.jpg`、
      `store/icon-1024.png`、`store/detail-1.jpg` … `detail-5.jpg`（逐张可读）。
- [ ] `store/screens/`：`real-window-audience-zh/en.png`、
      `real-window-presenter-zh.png`、`real-leaf-settings-zh/en.png`、
      `real-audience-home-zh.png`（空态）、`real-audience-import-zh.png`、
      `real-notes-empty-zh.png`、`real-legal-privacy-zh.png`（完整长帧）、
      `real-laser-center-red.png` 等 15 帧、`real-spotlight-r014/r025.png`、
      S10 白纱成对帧 `real-window-audience-veil-zh.png`（已确认提示胶囊 +
      BrandInk 选中按钮）与 `real-audience-veil-risk-zh.png`（首次风险卡）、
      S11 书签帧 `real-window-presenter-bookmarks-zh.png`（面板三行）、
      `real-leaf-bookmark-panel-zh/en.png`（双语）与
      `real-thumb-strip-zh.png`（第 2/5 页角标）；
      S13 书架帧 `real-audience-home-library-zh/en.png`（三行书架）、
      `real-audience-delete-deck-confirm-zh.png`（W1 确认宿主）与
      `real-confirm-delete-deck-zh.png`（leaf 删除确认卡）；
      重生成的 `real-window-audience-zh/en.png` 左上角可见 S13 Home 按钮。
- [ ] 现场复跑（约分钟级，离线）：
      `./gradlew --offline testDebugUnitTest`（271 测试 / 51 类）、
      `python3 -I tools/check_assets.py`（台账 22/22、`real_screens=56`）、
      `python3 -I tools/vibelab_check.py .`（FAIL 0；官方 starter 检查器同结果）、
      `node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .`
      （148 文件 0/0）。
- [ ] `docs/SPEC.md`（实际交付规格）、`docs/SOAK_CHECKLIST.md`（30 分钟协议 +
      风险→代码表）、`PRIVACY.md`（中英）、`THIRD_PARTY_NOTICES.md`、
      `ASSET_CREDITS.md`、`vibelab.yaml`。

**路演叙事红线**：不展示未录制的「真机视频」冒充实拍；不声称 PPTX 已支持；
不勾选 hand/eye tracking 特性；不把 JVM 截图称为设备截图；真机 soak 数据
未产生前只展示 `SoakSimulationTest` 与清单。

# 输入与键位映射 / Input & Key Mapping — SlideSpace

本文件与代码一致：全局键位仲裁在
`app/src/main/kotlin/io/github/boulea7/slidespace/app/input/SlideKeyRouter.kt`
（纯 Kotlin、可 JVM 测试），Android `KeyEvent` 适配与意图分发在
`ui/input/SlideKeyBridge.kt`。四条输入通道（注视捏合、手柄射线/扳机、
触屏/指针、物理键盘）最终都分发同一组 `SlideIntent`，因此行为等价。

## 物理键盘 / 外接键盘

| 按键 | 路由 | 行为 |
| --- | --- | --- |
| `→` / `PageDown` | `FLIP_NEXT` | 下一页（忽略长按自动重复） |
| `←` / `PageUp` | `FLIP_PREV` | 上一页 |
| `Space` | `FLIP_NEXT` | 下一页；焦点在按钮等控件上时不抢占（交给控件） |
| `Home` | `FIRST` | 回到第 1 页 |
| `End` | `LAST` | 跳到最后一页 |
| `P` | `TOGGLE_PRESENTER` | 打开/关闭 W2 演讲者窗 |
| `S` | `OPEN_SETTINGS` | 打开设置子窗；备注编辑器获得文本焦点时 `S` 正常输入文字 |
| `T` | `TIMER_TOGGLE` | 单页计时暂停/继续 |
| `R` | `TIMER_RESET` | 重置当前页 dwell 计时 |
| 按住 `L` | `LASER_MOVE_BEGIN` | 进入激光移动模式并切到 `LASER` 工具；按住期间方向键移动光点 |
| 松开 `L` | `LASER_MOVE_END` | 结束激光移动保持（光点按 3 秒淡出规则处理） |
| 激光保持中 `↑/↓/←/→`（含 DPAD） | `MOVE_UP/DOWN/LEFT/RIGHT` | 每次移动归一化步长 0.02；按住 `Shift` 为 0.08；结果夹紧到 `[0,1]` |
| `O` | `TOGGLE_POINTER` | 指针工具在 `NONE` 与 `LASER` 间切换；`SPOTLIGHT` 由工具轨按钮选择 |
| `B` | `TOGGLE_BLANK_VEIL` | S10 白纱遮屏开关：白色遮罩为纯绘制层、无 `clickable`/`pointerInput`，事件穿透到两侧翻页热区，遮屏中仍可翻页；首次使用且未确认风险时居中弹出强光提示卡，点「知道了，不再提示」后写入 `settings.veilRiskAcknowledged`（schemaVersion 仍为 1，旧 JSON 缺键默认 `false`） |
| `K` | `TOGGLE_BOOKMARK` | S11 书签开关：标记/取消**当前页**书签并原子落盘（`bookmarks/<sha>.json`）；W2 标题栏书签按钮为同一动作，书签列表面板的行跳转/删除走 `ToggleBookmarkAt(index)` |
| `C` | `NONE`（预留） | 字幕（S17）等后续功能键在当前切口中故意不消费；`B`、`K` 已从预留组拆出 |
| `Esc` | `BACK` | 通用返回：W2 书签列表面板打开时**先关面板**，否则按确认卡 → 续播提示 → 设置子窗 → 演讲者窗优先级返回；即使焦点在文本框也优先 |

备注编辑器内的 `Ctrl/Cmd+S` 由文本编辑层处理为立即保存（绕过 500ms 防抖）；
全局路由在 `textFocused` 时把除 `Esc` 外的按键交给编辑器。

## 手柄 / 射线 / 触屏 / 注视

- **手柄射线**：PICO Planar 窗口上的控制器射线以 Compose 指针事件送达
  `SlideCanvas` 的指针循环；`ControllerRayMapping` 用
  `LayoutCoordinates.localPositionOf` 与 `PointerMath` 把槽位像素映射为
  画布归一化坐标（含两侧 inset 补偿），纯数学部分由
  `ControllerRayMappingTest` 覆盖。
- **扳机 / 捏合 / 点击**：落在翻页热区、底部控制条、工具轨、缩略图或
  设置控件上时，走与键盘相同的 `Flip*` / `SetPointerTool` /
  `MovePointer` 等意图；按钮热区 ≥ 60dp。
- **按住拖动（激光/聚光工具激活时）**：指针位置持续分发
  `MovePointer(NormalizedPoint.clamped(...))`；激光在 `active=true`
  时全亮，瞄准（未按住）为 40% 强度，释放后保留最后位置并在 3000ms
  内线性淡出；系统「减少动效」时直接静止。
- **注视 + 捏合**：使用系统空间输入链驱动 Compose 可点击/热区，不需要
  任何运行时权限（Manifest 零 `uses-permission`、无 `INTERNET`）。
- **触觉**：W1 窗口组合层把 `LocalHandControllerHaptic` 包装为
  `SlideSpatialHaptics` 并挂到 `SlideHapticBridge`；翻页
  32/220/12ms、激光锁定 40/180/18ms、超时 60/120/24ms、导入完成
  32/220/14ms。容器侧 `GatedHapticPort` 与 UI 分发包装都受
  `settings.hapticsEnabled` 门控；平台触觉不可用或抛异常时静默 no-op，
  不使用 `Vibrator`、不申请权限。

## 测试对应

- 键位仲裁：`SlideKeyRouterTest`（含自动重复、文本焦点、L 保持 + DPAD、
  Shift 步长、Esc 优先级、`B -> TOGGLE_BLANK_VEIL`、`K -> TOGGLE_BOOKMARK`
  与 `C -> NONE` 预留拆分、19 条路由冻结清单、`kKeyTogglesBookmarkRoute`）。
- S11 书签用户面：`SlideControllerTest.toggleBookmarkTogglesAndPersists`
  （当前页 K/标题栏动作）与 `toggleBookmarkAtChangesArbitraryPageAndPersists`
  （面板任意页增删、越界忽略、`FakeBookmarkPort` 落盘、当前页不变）；
  `BookmarkPanelScreenshotTest` 产出
  `real-leaf-bookmark-panel-zh/en.png`（420×560dp → 840×1120）；
  `WindowInnerScreenshotTest.presenterBookmarkPanelChinese` 产出
  `real-window-presenter-bookmarks-zh.png`（2000×1520，面板三行）；
  `ThumbnailStripScreenshotTest` 锁定第 2/5 页角标；
  `InteractionFocusGuardTest.s11BookmarkSurfaceIsWired…` 做源码接线守卫。
- S10 白纱像素契约：`BlankVeilScreenshotTest` 产出
  `real-window-audience-veil-zh.png`（已确认风险，2560×1440，底部
  非交互提示胶囊 + 控制条选中态 BrandInk 按钮）与
  `real-audience-veil-risk-zh.png`（未确认，居中 GlassStrong 风险卡）；
  `SlideControllerTest.flipWhileVeilActiveStillAdvancesAndRenders` 锁定
  遮屏中翻页仍推进并请求渲染。
- 激光/聚光像素契约：`LaserCanvasScreenshotTest`（5 位置 × 3 颜色 = 15
  帧）、`SpotlightCanvasScreenshotTest`（ρ=0.14/0.25）。
- 45 分钟 soak：`SoakSimulationTest` 以确定性动作序列覆盖 L 键等价的
  `MovePointer`、工具循环、三色与半径全程等路径。
- 真机采样命令与 R1–R6 验收见 `SOAK_CHECKLIST.md`；Agent 不运行 adb，
  安装、佩戴、采样与提交由机主完成。

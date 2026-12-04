# SlideSpace 稳定性清单：45 分钟主机模拟 + 30 分钟头显 R1–R6 / Soak Checklist

> 适用版本：SlideSpace 1.0，包名 `io.github.boulea7.slidespace`，目标设备
> PICO Space Pro（B3110 / SM8850P / PICO OS 6 / Android 16），PICO Spatial SDK 6.3.4。
> 本清单对应 SlideSpace SPEC §10 的两层稳定性证据：
>
> 1. **代码侧（CI 必跑，已随 WP10 交付）**：`app/src/test/kotlin/io/github/boulea7/slidespace/state/SoakSimulationTest.kt`
>    —— 固定种子 `20261204L`、假时钟每秒 +1000 ms、2700 tick = 45 模拟分钟，
>    驱动生产 `SlideController` + 真实原子 JSON Store / DeckLibrary / 真实 `DeckImporter`
>    与计数渲染替身；同种子双跑比对动作日志 SHA-256 与计数键。实测结果见 §6。
> 2. **真机侧（本清单 §1–§5、§7）**：Space Pro 上连续 30 分钟 R1–R6 六轮业务循环，
>    每 5 分钟采样内存 / 帧率 / 热 / fd / 日志，产出脱敏报告
>    `docs/soak-slidespace-<YYYYMMDD>.md`（模板：[`soak-slidespace-template.md`](soak-slidespace-template.md)）。
>
> **职责边界（硬约束）**：构建、脚本、判据、模板与 JVM 浸泡由 Agent 在仓库内完成；
> **Agent 不运行 adb、不连接设备、不佩戴头显**。APK 安装、头显佩戴、六轮操作、
> 每 5 分钟采样、报告填写与赛事提交均由机主（用户）本人执行；Agent 可协助整理
> 用户回传的日志与汇总，但不得编造任何真机数据。

## 1. 开始前（约 3 分钟）

1. 头显电量 ≥ 80% 或全程接电；设备通风，不放在密闭包/盒中（SPEC §9 散热红线）。
   确认全程离线：`app/src/main/AndroidManifest.xml` 声明**零 `<uses-permission>`、
   无 `INTERNET`**，`ManifestContractTest` 在 CI 守门；首屏不应出现任何权限弹窗。
2. 由 Agent 或用户在仓库根目录构建候选包（构建不需要设备）：

   ```sh
   export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
   export ANDROID_HOME="$HOME/Library/Android/sdk"
   ./gradlew --offline testDebugUnitTest assembleDebug assembleRelease assembleDebugAndroidTest
   ```

   产物（WP10 矩阵实测体积，均低于 APK < 40 MB 硬目标）：

   | 包 | 路径 | 约体积 | 用途 |
   | --- | --- | --- | --- |
   | Debug | `app/build/outputs/apk/debug/app-debug.apk` | 31 MB | 真机采样、`run-as` 注入演练 |
   | Release unsigned | `app/build/outputs/apk/release/app-release-unsigned.apk` | 25 MB | 本机对齐/门禁；云签名后用于提交 |
   | androidTest | `app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk` | 0.8 MB | 插桩测试编译产物（设备上另跑） |

   记录候选包 SHA-256 与提交号（填入报告 §0）：

   ```sh
   shasum -a 256 app/build/outputs/apk/debug/app-debug.apk
   git rev-parse HEAD
   ```

3. 由**用户本人**安装（Agent 不执行 adb）：

   ```sh
   adb devices
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   # 或 release 包：
   adb install -r app/build/outputs/apk/release/app-release-unsigned.apk
   ```

   记录 `Success` 或失败原因；签名不一致时先卸载旧包（卸载会清掉应用私有数据，属预期）。
4. 冷启动并记录 TotalTime（Activity 全名以 Manifest 为准）：

   ```sh
   adb shell am start -W -n io.github.boulea7.slidespace/.platform.SlideActivity
   ```

   首屏核对：HOME 库页、原创 S18 样片卡（代码生成的 10–12 页中英双语样片，
   不随包内置 PDF）、「打开 PDF / Open PDF」入口；W1 为纯白液态玻璃 16:9 观众窗，
   无黑边、无近黑填充。
5. 电脑端开一个采样终端，记录基线并清空日志缓冲：

   ```sh
   adb shell pidof io.github.boulea7.slidespace        # 记录起始 PID，30 分钟内除 force-stop 演练外不应变化
   adb logcat -c
   adb shell dumpsys meminfo io.github.boulea7.slidespace | grep -E "TOTAL PSS|TOTAL RSS|Java Heap|Native Heap"
   adb shell dumpsys thermalservice | grep -E "mStatus|ThermalStatus" | head
   adb shell 'for z in /sys/class/thermal/thermal_zone*; do echo "$z $(cat $z/type) $(cat $z/temp)"; done'
   PID="$(adb shell pidof io.github.boulea7.slidespace | tr -d '\r')"
   adb shell ls /proc/"$PID"/fd | wc -l                  # 起始 fd 数，作为泄漏基线
   ```

6. 物料准备（P0 轮）：用户自有的 **12 页以上 PDF 至少 2 个**、一个 **36/50 页大 PDF**、
   一个损坏或加密 PDF（验证坏源横幅）；蓝牙/外接键盘（键位见 [`KEY_MAPPING.md`](KEY_MAPPING.md)：
   `→/Space/PageDown` 下一页、`←/PageUp` 上一页、`Home/End`、`P` W2、`S` 设置、
   `T` 计时暂停、`R` 重置、`O` NONE↔LASER、按住 `L` + 方向键移动激光、`Esc` 返回）；
   中英切换清单；把计时目标临时设为 30 s 用于超时验证。
   P1 追加物料（仅 §2 末「P1 追加轮」使用）：20 张图片（含 1 张坏图）与一个图片文件夹。

## 2. 30 分钟 R1–R6 六轮业务循环（P0 切口，每轮约 5 分钟）

不要只挂着应用：每轮都要有真实主动作。P0 构建（WP1–WP10，功能 S01/S03/S04/S05/S06/
S07/S08/S09/S12/S14/S16/S18）中 S02 图片多选/文件夹、S10 白纱 UI、S11 书签 UI 入口、
S17 字幕条尚未注册入口，因此下表 R2/R5 只跑 P0 真实路径；P1 步骤在 §2.1 追加，
P1 包补齐后在**同一份报告**追加章节补跑（SPEC §10.2 P0 切口约定）。

| 轮次 | 时段 | 主动作（真实使用） | 必含覆盖与记录 |
| --- | --- | --- | --- |
| **R1 冷启动样片** | 0–5 min | `am start -W` 记 TotalTime/WaitTime（目标 ≤ 3 s 可交互）；打开 S18 原创样片，等其代码生成并入库后逐页翻完 10–12 页；凝视+捏合（不持手柄）翻一遍，再用键盘翻一遍 | 首帧无黑边/无半切；样片与用户 PDF 走同一导入/哈希/渲染路径；记录翻页主观延迟与（如有）渲染计时；无权限弹窗；起始 PID |
| **R2 PDF 导入** | 5–10 min | 系统文件选择器（SAF OpenDocument）选一个 ≥12 页自有 PDF 导入，观察进度与打开；**同一 PDF 再导入一次**，核对命中 `decks/<sha256>.pdf` 同一副本、同一 deck id；再导入 36/50 页大 PDF；用系统分享（ACTION_SEND）或 VIEW 入口各打开一次 PDF；导入一个损坏/加密 PDF | 哈希命名与去重（debug 包 `run-as ... ls -l files/slidespace/decks/`）；坏源出现 `pdf_open_failed` 双语横幅、回 HOME、库中无新增行、不崩溃；VIEW/SEND 冷/热启动各一次 |
| **R3 翻页压力** | 10–15 min | 三条输入通道各翻 ≥ 30 页：凝视+捏合、手柄射线+扳机、物理键盘；快速连翻 50 次；W2 缩略条跳转 20 次；拖动 W1 标题栏缩放窗口 3 次触发宽度分档重渲染；最后连翻 100 次 | 页码单调、无越界；W1 与 W2 当前页/下一页/缩略焦点同次一致；缩放后重渲染无错位/黑边；`gfxinfo` 分段帧数据；**fd 计数前后对比无增长**（PdfRenderer/ParcelFileDescriptor 不泄漏） |
| **R4 W2 与计时** | 15–20 min | 按 `P` 打开 W2 演讲者窗；在备注编辑器输入约 200 字中英混合多行文本，停笔观察 500 ms 自动保存与「已保存」态，再用 `Ctrl/Cmd+S` 立即保存；设置中把计时目标设为 30 s，在同一页停留越过 30 s 核对超时数字/变色与「已超时」文案；`T` 暂停后多等 2 s 核对计时冻结，再 `T` 恢复；`R` 重置当前段；反复开关 W2 累计向 ≥30 次推进 | 备注落盘（`run-as` 查 `files/slidespace/notes/<sha>.json`）；暂停不计入、重置清零；关 W2 后 W1 翻页/计时继续，重开 W2 恢复同页/备注/计时/缩略滚动；`dumpsys window` 与 `dumpsys activity activities` 中窗口/Activity 数恒定 |
| **R5 演讲工具** | 20–25 min | 激光移动 ≥ 50 点：手柄按住扳机拖动与键盘「按住 L + 方向键」各约一半（键盘步长 0.02、Shift 0.08），覆盖四角/中心/越界；激光三色（品牌青 `#12B5AC`、红、琥珀）各切换并移动；聚光灯半径从 14%→19.5%→25% 全行程 ≥ 3 轮；`O` 在 NONE/LASER 间切换；`Esc` 验证返回优先级 | 激光点夹紧在画布内、释放后 3 s 淡出（或系统减动效下静止）；聚光圈外压暗且全图无纯黑；触觉脉冲（翻页 32/220/12 ms、激光锁定 40/180/18 ms）稳定无马达卡死；手柄/凝视/键盘四通道等价 |
| **R6 持久化/损坏/清空** | 25–30 min | `adb shell am force-stop io.github.boulea7.slidespace` 两次（约 26、28 min）后冷启动，重开同一 PDF 核对续播提示「回到第 N 页？」、备注/书签/逐页 dwell 保留；debug 包用 `run-as` 截断 `files/slidespace/notes/<sha>.json` 主文件后重开，核对 `.bak` 恢复；再把主文件与 `.bak` 同时写坏，核对 `.corrupt-<epoch>` 隔离与空数据重启不崩、出现恢复提示；设置 → 清除全部数据 → 确认，核对私有根重建为五个空目录并回 HOME；重开 S18 翻 5 页收尾 | 两次 force-stop 后 JSON/索引/续播完整；主坏→BACKUP 恢复且备注非空；主备双坏→`notes/*.corrupt-*` 隔离、空启动无 FATAL；ClearAll 后 `files/slidespace/` 恰为 `decks/ notes/ bookmarks/ resume/ dwell/` 五个空目录、缓存归零、回 HOME；W2 开关累计 ≥30 次的窗口数核对在此轮汇总 |

输入优先级：头显内以凝视+捏合 / 手柄射线为主路径；键盘用于截图与兜底。
**任一输入通道完全失效超过 10 秒即记为缺陷**，不得因键盘可用而跳过眼手/手柄路径。
每轮结束在报告 §1 记录实际时长、完成度与带时间点的观察。

### 2.1 P1 追加轮（P1 包交付后补跑，写入同一报告的追加章节）

- **S02 图片导入**：SAF 多选 20 张图片（含 1 张坏图）成页、自然排序；`ACTION_OPEN_DOCUMENT_TREE` 选图片文件夹；坏图报告但好图成 deck；模拟树授权失效时出现中文重选引导。
- **S10 白纱**：白纱开关 ≥ 10 次，核对纯白半透明 veil（绝无近黑填充）、首次暗光风险行、遮屏时翻页照常、W2 不受影响、一键恢复。
- **S11 书签**：W2/控制条书签增删 ≥ 10 次，核对 `bookmarks/<sha>.json` 与界面集合一致、重开保留。
- **S17 字幕**：Fake 本地字幕源中英 cue 时序（3–6 s/条）与开关；真实网络转写不在 P0/P1 范围。
- 控制器层的白纱/书签/语言/工具 churn 已由 `SoakSimulationTest` 在 JVM 侧以 2700 tick 覆盖（白纱 270 次、书签 270 次且每 tick 与 JSON 对账），但**真机 UI 入口与 Spatial 组合行为仍须上述追加轮验收**。

## 3. 每 5 分钟采样与观察（检查点 0/5/10/15/20/25/30 min）

每个检查点花约 30 秒，在电脑端执行以下命令并把数值誊入报告 §2 表（建议每轮开始前
`adb logcat -c` 与 `gfxinfo reset`，使分段数据对应最近 5 分钟）：

```sh
PKG=io.github.boulea7.slidespace

# 1) 进程 PID（force-stop 演练外必须恒定）
adb shell pidof "$PKG"

# 2) 内存：TOTAL PSS / RSS 与 Java/Native Heap（关注稳态与单调爬升）
adb shell dumpsys meminfo "$PKG" | grep -E "TOTAL PSS|TOTAL RSS|Java Heap|Native Heap"

# 3) 帧率：先 reset，5 分钟操作后取 Total/Janky/90/95/99，再 reset 进入下一段
adb shell dumpsys gfxinfo "$PKG" reset
# ... 执行该 5 分钟 R 轮操作 ...
adb shell dumpsys gfxinfo "$PKG" | grep -E "Total frames|Janky frames|90th|95th|99th"

# 4) 热：ThermalStatus 与各 thermal_zone 温度（末 10 分钟应趋平、无 THROTTLING）
adb shell dumpsys thermalservice | grep -E "mStatus|ThermalStatus" | head
adb shell 'for z in /sys/class/thermal/thermal_zone*; do echo "$z $(cat $z/type) $(cat $z/temp)"; done'

# 5) 文件描述符计数（PDF/PFD/缓存句柄泄漏的核心指标；R3 百连翻后必须回到基线附近）
PID="$(adb shell pidof "$PKG" | tr -d '\r')"
adb shell ls /proc/"$PID"/fd | wc -l
# 如需分类，查看 fd 指向（只记录计数与异常增长类型，勿贴完整设备路径到公开报告）：
adb shell ls -l /proc/"$PID"/fd | grep -E "pdf|ParcelFile|socket|anon_inode" | wc -l

# 6) 崩溃 / ANR / 渲染 / 存储日志（检查点后回看；标签以实际代码 Tag 为准）
adb logcat -d | grep -E "FATAL EXCEPTION|ANR in $PKG|E AndroidRuntime|SlideSpace|PdfDeckRenderer|PageCache|RenderWidth|DeckImporter|JsonAtomic|SlideController" | tail -100

# 7) 私有数据落盘产物（仅 debug 可 run-as；release 不可调试时用 meminfo/fd/logcat 佐证）
adb shell run-as "$PKG" ls -l files/slidespace/ files/slidespace/decks/ files/slidespace/notes/ files/slidespace/bookmarks/ files/slidespace/resume/ files/slidespace/dwell/ 2>/dev/null
```

可选的底层自动监护（若本机 kit 提供 `spacepro` CLI；SPEC §10.2 给出的命令）：

```sh
spacepro xr soak-test --package io.github.boulea7.slidespace --duration 1800 --interval 30 --json \
  | tee docs/soak-slidespace-<YYYYMMDD>-auto.json
```

头显上同时用眼睛/手感记录：白色玻璃在转头时是否闪烁/重影/黑边；快速连翻与窗口缩放后
是否出现错位、白屏、占位页；激光/聚光是否偶发无响应或需点两次；机身温度是否烫到无法
长时间佩戴、是否降频导致动画/翻页变慢；W2 开关后是否有残留窗口或重复触觉。

**渲染 p50/p95 采集说明**：SPEC §9 的单页渲染闸门（全页 p50 ≤ 120 ms、p95 ≤ 200 ms；
缩略 p95 ≤ 40 ms；缓存未命中全帧 ≤ 250 ms）是**真机目标而非已验证承诺**，JVM 测试
不断言帧时间。当前 `PdfDeckRenderer` 未输出逐页耗时日志；机主可用以下任一方式采集并
填入报告 §3：(a) 对 R1/R3 过程录屏（≥ 60 fps，最好 90 fps 系统录屏）后逐帧统计
翻页到新页像素稳定的耗时；(b) 用 `gfxinfo` 分段帧分布佐证；(c) 由开发者在
`PdfDeckRenderer.requestPage` 的光栅化段临时加 `System.nanoTime()` 计时日志
（Tag 如 `SlideRender`，输出 `pageMs=`/`thumbMs=`），用该 debug 包采样后移除或
转为正式诊断日志。超标时按 SPEC §9 先做相邻页预取 / 128 px 宽度分档 / 降配置，
并把结论回写 SPEC 与报告 §8。

## 4. 通过 / 不通过判据

**通过（全部满足才可提交赛事包）：**

1. 30 分钟 **0 崩溃、0 ANR、0 非演练性进程重启**（PID 恒定；R6 两次 `force-stop`
   是计划内演练，重启后数据完整）；logcat 无 `FATAL EXCEPTION` / `ANR`。
2. R1–R6 六轮可在 30 分钟内完成；无卡死；四条输入通道无任一失效 > 10 s。
3. 内存：`TOTAL PSS` 在首 5–10 分钟随样片/缓存上升后进入稳态；末 10 分钟均值相对
   第 5–10 分钟增长 **< 20%**，无每 5 分钟持续 +数十 MB 的单调泄漏；稳态目标
   **≤ 400 MB**、红线 **600 MB**。
4. 帧率：90 Hz 下交互稳态 App 帧 ≥ 80 fps；`gfxinfo` 90 百分位帧 ≤ 11.1 ms；
   `Janky frames` 占比 < 5%；无连续掉帧段。
5. 渲染：报告 §3 的 p50/p95 样本按闸门评审（全页 120/200 ms、缩略 40 ms、
   未命中全帧 250 ms）；超标项有优化或 SPEC 回写结论，不得在报告中把目标写成已验证。
6. 缓存与句柄：页缓存字节账本 ≤ 48 MB、缩略 ≤ 16 MB（生产 `PageCache` 常量与
   `SoakSimulationTest` 账本同口径）；位图总驻留红线 96 MB；R3 百连翻与 R6 后
   `/proc/<pid>/fd` 计数回到基线附近、无持续增长。
7. 热：`thermalservice` 无 THROTTLING / SEVERE / CRITICAL；末 10 分钟各
   `thermal_zone` 温度趋平；无因过热导致的降频或无法佩戴。
8. 数据：原子 JSON 始终合法；两次 force-stop 后备注/书签/续播/dwell 完整；
   notes 主文件截断经 `.bak` 恢复；主备双坏被隔离为 `.corrupt-<epoch>` 且空启动不崩；
   清除全部数据后根目录重建为五个空目录并回 HOME。
9. 多窗：W2 开合累计 ≥ 30 次后，`dumpsys window` / `dumpsys activity activities`
   中 SlideSpace 的 WindowContainer / Activity 数恒定，无残留窗口；关闭 W2 不停止
   演讲（当前页与计时继续），重开状态一致。
10. 仓库门禁全绿（Agent 侧已执行，结果贴报告 §7）：
    `./gradlew --offline testDebugUnitTest assembleDebug assembleRelease assembleDebugAndroidTest`
    全绿（含 `SoakSimulationTest` 双跑哈希相等）；
    `python3 -I tools/vibelab_check.py .`（FAIL 0）；
    `python3 -I tools/check_assets.py`（`check_assets: OK`）；
    `node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .`（0 error）；
    `python3 -I -m unittest discover -s tools` 与 `python3 -m py_compile tools/*.py`；
    `bash scripts/check-ip-gate.sh`、`bash scripts/zero-leak-audit.sh`、
    `bash scripts/verify-licenses.sh`。

**不通过（任一即失败，修复后重跑完整 30 分钟）：** 任何非演练 FATAL/ANR/重启；
PSS 单调线性增长伴卡顿或系统杀进程；fd/PFD/缓存句柄泄漏；JSON 损坏且未进入恢复；
W1/W2 半切、重叠、黑边阻断操作；明显过热降频；激光/聚光/输入链路失效；
W2 开关导致窗口或 Activity 残留增长。

## 5. 30 分钟风险 → 代码位置审计表

| 风险类别 | 代码位置 | 现状与防护 | 真机关注点 |
| --- | --- | --- | --- |
| PDF 光栅化与 PFD/句柄生命周期 | `app/src/main/kotlin/io/github/boulea7/slidespace/render/PdfDeckRenderer.kt`（单一 `slidespace-pdf` 串行 executor；`PdfRenderer` 开/关逐页；缩略 RGB_565）、`render/RenderWidthPolicy.kt`（宽 `min(1920, 画布物理宽)`、缩略 320 / 下一页 360、128 px 分档、竖版宽 cap 1440） | 绝不在主线程 open/render；坏 PDF 抛异常 → `pdf_open_failed`/占位页不崩；androidTest `SamplePdfBuilder` 编译守门 | R1/R3 百连翻后 fd 计数；§3 渲染 p50/p95；缩放重渲染 |
| 位图缓存字节预算与回收 | `render/PageCache.kt`（两个 access-order `LinkedHashMap` LRU，按 `allocationByteCount`；页 48 MB / 缩略 16 MB；超预算驱逐；BitmapPool 每桶 ≤ 4；InUse 位图替换/`onDispose` 后 recycle）、`render/BitmapPool.kt` | `PageCacheTest` 用字节桩断言预算/LRU/两池独立；`SoakSimulationTest` 用字节账本每 tick 断言 48/16 MB（实测峰值页 45 MiB、缩略约 5.3 MiB） | meminfo Native/Java Heap 与 PSS 趋势；长翻页后无位图泄漏 |
| 单一状态 / 双窗一致 | `app/SlideController.kt`（唯一 `StateFlow<SlideState>` + 封闭 `SlideIntent` + 纯 reduce）、`app/SlideState.kt` | W1/W2/设置收集同一状态；W2 开关是纯 flag，关窗不销毁控制器/计时器/渲染器；直接 executor 让 JVM 测试同步覆盖 | R4 W2 ≥30 次窗口数恒定；W1/W2 页码/计时/备注同源 |
| 逐页 dwell / 暂停 / 超时 | `domain/DwellTimer.kt`、`domain/TimerSnapshot.overtimeSeconds`；UI tick 循环分发 `SlideIntent.Tick` | 假时钟测试覆盖翻页结算、暂停冻结、R 清段；soak 每 5 分钟暂停 + 30 s 临时目标窗口断言超时 ≥1 s | R4 暂停 2 s 不计数、30 s 超时变色文案、R 重置 |
| 原子 JSON / 备份 / 隔离 | `data/JsonAtomicStore.kt`（tmp + fsync + 复制 `.bak` + 原子 rename；主→bak→`.corrupt-<epoch>` 恢复）、`data/NotesStore.kt`、`BookmarkStore.kt`、`ResumeStore.kt`、`DwellStatsStore.kt`、`data/DeckLibrary.kt` | 存储单测覆盖原子写/双坏隔离；soak 真实临时目录跑 2700 tick，每 tick 对账书签 JSON、resume 索引、dwell `sum==total`、无 `.tmp` 残留；1150 tick 截主文件验 BACKUP、1650 tick 双坏验 QUARANTINED | R6 force-stop ×2、run-as 截断/双坏、清除全部 |
| 导入复制 / SHA-256 去重 / 坏源 | `import/DeckImporter.kt`（64 KiB 单遍复制+摘要、同长度同哈希复用、计数失败无库行）、`import/PdfPageCounter.kt`、`data/SlidespaceDataClear.kt` | `DeckImporterTest` 与 soak 种子阶段：8 个确定性虚拟 deck（12–50 页）各导 3 次 = 24 次导入只落 8 个规范 PDF/8 行索引；80 次 churn 含固定 5% 坏源（本次 6 次） | R2 同 PDF 重导同副本；坏 PDF 横幅；`decks/` 文件数 |
| 四通道输入与坐标映射 | `app/input/SlideKeyRouter.kt`、`ui/input/SlideKeyBridge.kt`、`ui/audience/ControllerRayMapping.kt`、`domain/PointerMath.kt` | 键位仲裁单测覆盖自动重复/文本焦点/Esc 优先/L 保持步长；射线映射纯数学有构造断言；soak 分发 270 次 `MovePointer`（含四角/中心/越界） | R3/R5 三通道各 30 页/50 点；失效 >10 s 记缺陷 |
| 触觉 / 平台能力降级 | `spatial/SlideSpatialHaptics.kt`、`spatial/HapticPort` 桥接、`ui/SlideRoot.kt` attach | 脉冲参数冻结、全 try/catch、受 `hapticsEnabled` 门控；无宿主/平台异常时 no-op；不使用 Vibrator、不申请权限 | R1/R5 触觉一致性、无持续震动/马达卡死 |
| 动画与帧成本 | `ui/audience/LaserCanvas.kt`、`ui/audience/SpotlightCanvas.kt`（时间戳驱动、3 s 淡出、减动效静止） | 无无限动画循环；Canvas 像素门截图断言三色命中与聚光无纯黑；soak 不涉及真实帧 | R5 拖动/淡出帧率；gfxinfo jank |
| 权限 / 网络 / 隐私 | `app/src/main/AndroidManifest.xml`、`PRIVACY.md`、`app/src/main/assets/legal/privacy.md` | 零 uses-permission、无 INTERNET；`ManifestContractTest` 与 LegalAssetsTest 守门；IP/泄漏/许可三门禁 | 首屏无权限弹窗；飞行模式全流程可用 |

## 6. 自动化 JVM 浸泡结果（确定性，代码侧前置门禁）

测试：`app/src/test/kotlin/io/github/boulea7/slidespace/state/SoakSimulationTest.kt`
（纯 JUnit4 + `TemporaryFolder`，无 Robolectric；固定 `SOAK_SEED=20261204L`；
`FakeClock` 起点 `1_764_800_000_000` ms，每 tick 推进 1000 ms；同一驱动用同一种子
在两个独立临时目录各跑一遍，断言动作日志 SHA-256 与计数键完全一致、tick=2700、
双跑墙钟 < 60 s）。

复现：

```sh
export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew --offline :app:testDebugUnitTest --tests "io.github.boulea7.slidespace.state.SoakSimulationTest"
```

2026-12-04 本机实跑（JUnit XML `app/build/test-results/testDebugUnitTest/TEST-io.github.boulea7.slidespace.state.SoakSimulationTest.xml`，
tests=1 failures=0 errors=0，类耗时 2.735 s）原样 `SOAK_SUMMARY`：

```
SOAK_SUMMARY seed=20261204 ticks=2700 flips=1225 notes=270 pointerMoves=270 w2Toggles=54 languageSwitches=25 roundTrips=9 forceStopReloads=3 clearAll=1 badSources=6 recoveryBackups=1 quarantine=1 bookmarkPeak=15 cachePagePeak=45MiB cacheThumbPeak=5400KiB actionHash=b38197d6f4a2c7eb wallMs=2725
```

（单独重跑时 `wallMs` 随机器负载变化，计数与 `actionHash` 恒定；`actionHash` 打印
前 16 位，测试内比对的是完整 SHA-256。）

覆盖要点：8 个确定性字节虚拟 deck（页数 12/15/18/20/22/24/36/50）经**真实
`DeckImporter`** 各导入 3 次证明 SHA-256 复用与索引去重（24 次导入 → 8 个规范 PDF、
8 行库索引）；80 次 churn 含固定 5% 坏源（本次 6 次，计数器抛异常 → 失败结果、
无库行）；2700 tick 内有效导航 1225 次（Home/End/±1 翻页/缩略条随机跳转，
每次成功转移都经生产控制器结算 dwell 并同步写 resume/dwell）；270 条中英多行备注
跨越 ManualDebouncer 合并键并每 25 条强制 flush；270 次指针移动覆盖八点
（中心/四角/越界）；工具 NONE/LASER/SPOTLIGHT 全循环；激光三色与聚光三半径各
≥6 轮；书签 270 次切换且每 tick 与 `BookmarkStore` JSON 集合相等（峰值 15）；
白纱 270 次；W2 开合 54 次且断言页码/计时快照不变；设置窗 34 次；语言切换 25 次；
9 次 5 分钟标记 save→load 往返；tick 900/1800/2400 三次硬杀重建（同目录新 Wiring，
断言续播提示/书签/库行数/设置完整）；tick 1150 notes 主文件截断 → `.bak` BACKUP
恢复且备注非空；tick 1650 主备双坏 → `.corrupt-*` 隔离 + 空结果；5 个检查点的
暂停冻结断言与 30 s 临时目标 32 tick 超时窗口（断言 overtime ≥ 1 s）；tick 2700
后 ClearAllData → 确认 → HOME、deck 为空、账本归零、根目录恰为五个空 kind 目录。
每 tick 不变量：currentIndex 在界内；书签==JSON；resume 文件==当前页（存在时）；
dwell `perPageMs.sum()==totalMs` 且非负；页/缩略账本 ≤ 48/16 MB（峰值 45 MiB /
约 5.3 MiB）；无 `.tmp` 残留；无未捕获异常。

**模拟能证明**：生产控制器 + 真实文件存储 + 真实导入管线在 45 分钟、2700 个秒级
决策、三次硬杀重建、损坏恢复与清空下不抛异常、不变量不破坏、缓存字节有界、
持久化往返与重载一致、同种子动作序列跨运行可复现。

**模拟不能证明（必须靠 §1–§5 真机协议）**：真实 Compose/Spatial 重组与 Skia/
PdfRenderer 光栅化帧时间、PICO Spatial 容器同屏与光照、SM8850P 调度/IO 时序、
PSS/温控/降频、凝视+捏合与手柄射线的真实链路、真机文件系统与 `run-as`/
force-stop 行为、触觉硬件。因此本清单的 30 分钟佩戴记录仍是赛事准入必需交付物。

## 7. 3 分钟路演实录脚本（P0 切口，前 15 秒固定钩子）

录制真实头显画面（或系统录屏；不使用任何第三方课件/截图素材，画面只出现
SlideSpace 自身界面与 S18 原创样片）：

1. **0–15 s 钩子**：纯白液态玻璃 W1 上是原创样片第一页，视线落到翻页热区 →
   捏合（或按 `→`），页面切换、手柄 32 ms 轻触觉；字幕「空间课件 SlideSpace ·
   开源 MIT · 零权限 · 全离线双窗课件」。
2. 15–50 s：从系统选择器打开一个用户自有 PDF，展示哈希私有库与进度；用键盘
   `→/Space`、手柄射线扳机、凝视捏合各翻几页，字幕说明四通道等价。
3. 50–95 s：按 `P` 打开 W2 演讲者窗（双窗同屏），输入中英多行备注展示自动保存；
   `T` 暂停、`R` 重置；把计时目标设 30 s 展示超时提示。
4. 95–135 s：切激光工具，三色与手柄/`L`+方向键移动光点；切聚光灯展示半径行程
   与圈外压暗（无纯黑）。
5. 135–165 s：缩略条跳转 + `Home/End`；`Esc` 演示返回优先级；关闭 W2 后
   W1 演讲与计时继续，重开恢复同一页。
6. 165–180 s：设置子窗切 English 即时双语、激光色/聚光半径/计时目标；
   收尾字幕「MIT 开源 · 零权限无 INTERNET · 完全离线 · github.com/Boulea7/slidespace-xr」。
   若 R6 已完成，可加 5–10 s 证据镜头：force-stop 后重开出现续播卡、备注仍在。

P1 镜头中，**白纱一键恢复 `B`（S10）已于 2026-12-05 交付**：控制条白纱按钮 +
`B` 键 + 首次风险确认持久化，并有 `BlankVeilScreenshotTest` 两张 2560×1440
像素门帧（`real-window-audience-veil-zh.png`、`real-audience-veil-risk-zh.png`）
与 `SlideControllerTest.flipWhileVeilActiveStillAdvancesAndRenders` 锁定遮屏翻页；
真机手感与 Spatial 组合行为仍按 R1–R6 追加轮验收。书签、图片多选/文件夹、
字幕 cue 仍在 P1 包补齐并通过追加 soak 轮后加入同一脚本。

报告模板：[`soak-slidespace-template.md`](soak-slidespace-template.md)
（复制为 `docs/soak-slidespace-<YYYYMMDD>.md`；设备序列号/账号/内网标识脱敏，
原始 dump 不提交含序列号的文件）。

# SlideSpace 真机 30 分钟 Soak 报告（模板）

> 复制本文件为 `docs/soak-slidespace-<YYYYMMDD>.md` 并填写实测证据。
> **设备序列号、账号、内网地址等可识别信息一律脱敏**（序列号写成 `PB3110-****`
> 形式，不要写完整串；原始 `dumpsys`/logcat 存档若含序列号，不要提交到公开仓）。
> 操作手册、采样命令与通过判据见 [`SOAK_CHECKLIST.md`](SOAK_CHECKLIST.md)；
> 本模板只记录证据，不预设结论。
>
> **职责边界**：Agent 不运行 adb、不佩戴设备、不提交赛事包；本报告由机主（用户）
> 执行 R1–R6 并填写，Agent 可协助整理回传日志与汇总，但**不得编造真机数据**。
> 没有实测的格子写「未测」并说明原因，不得用 JVM soak 结果替代真机数据。

## 0. 环境与版本

| 项 | 记录 |
| --- | --- |
| 日期 | `<YYYY-MM-DD>` |
| 报告人 | `<用户/机主>` |
| 设备型号 | PICO Space Pro（B3110）/ 其他 `<型号>` |
| 设备序列号（脱敏） | `PB3110-****` |
| PICO OS 版本 | `<实测，如 PICO OS 6.x>` |
| Android / API | `<Android 16 / API 35 实测>` |
| 芯片 / 内存 | SM8850P / `<实测 RAM>` |
| Spatial SDK | 6.3.4（构建依赖） |
| APK 来源 | debug `app-debug.apk` / release unsigned / 云签名 `<构建号>` |
| APK SHA-256 | `<shasum -a 256 app/build/outputs/apk/<variant>/<apk>>` |
| 仓库提交 | `<git rev-parse HEAD 输出；含 WP10 SoakSimulationTest 的提交>` |
| 安装命令结果 | `adb install -r ...` → `<Success / 失败原因>` |
| 冷启动命令 | `adb shell am start -W -n io.github.boulea7.slidespace/.platform.SlideActivity` |
| TotalTime / WaitTime | `<ms>` / `<ms>`（目标 TotalTime ≤ 3000 ms） |
| 起始 PID / 结束 PID | `<pid>` / `<pid>`（计划外不一致即中途重启） |
| 电量 / 供电 | `<≥80% 或接电>` |
| 网络状态 | `<飞行模式/离线验证；Manifest 零权限、无 INTERNET>` |
| 输入设备 | 手柄 `<型号/电量>`、蓝牙/外接键盘 `<型号>`、凝视链路 |
| 测试 PDF 物料 | `<文件名脱敏、页数、大小；含 12+ 页 ×2、36/50 页 ×1、坏 PDF ×1>` |

## 1. R1–R6 六轮循环记录（P0 切口）

| 轮次 | 计划时长 | 实际时长 | 完成 | 缺陷 / 观察（含时间点） |
| --- | --- | --- | --- | --- |
| R1 冷启动 S18 样片（`am start -W`、样片生成打开、逐页翻完、眼手+键盘各一遍） | 5 min | `<>` | ✅/❌/⏭️ | `<TotalTime、首帧可交互时间、样片页数、渲染主观延迟、权限弹窗有无>` |
| R2 PDF 导入（SAF ≥12 页、同 PDF 重导去重、36/50 页大文件、VIEW/SEND、坏 PDF 横幅） | 5 min | `<>` | ✅/❌ | `<decks/ 哈希文件数、库行数、去重命中、坏源 key、冷热启动>` |
| R3 翻页压力（三通道各 ≥30 页、连翻 50、缩略跳转 20、缩放 3 次、百连翻） | 5 min | `<>` | ✅/❌ | `<页码单调性、W1/W2 一致、缩放重渲染、fd 前后值、gfx 分段>` |
| R4 W2 与计时（备注 200 字 + 500ms/Ctrl+S、目标 30s 超时、T 暂停、R 重置、W2 累计 ≥30） | 5 min | `<>` | ✅/❌ | `<备注 JSON、超时文案/变色、暂停冻结毫秒、窗口数、重开恢复>` |
| R5 演讲工具（激光 50 点两通道、三色、半径三档 ×3 轮、O 切换、Esc 优先级） | 5 min | `<>` | ✅/❌ | `<坐标夹紧、淡出、聚光无纯黑、触觉、输入失效记录>` |
| R6 持久化/损坏/清空（force-stop ×2、截断 .bak、双坏隔离、ClearAll、重开样片 5 页） | 5 min | `<>` | ✅/❌ | `<续播页、恢复 outcome、.corrupt 文件数、清空后目录、PID>` |

P1 追加轮（P1 包交付后补跑，无则写「P1 未交付，本轮未测」）：

| 追加项 | 结果 | 证据 |
| --- | --- | --- |
| S02 图片多选 20 张含 1 坏图 + 文件夹 TREE + 授权失效引导 | ✅/❌/⏭️ | `<成页数、坏图报告、自然排序、引导文案>` |
| S10 白纱 ×10（无近黑、风险行、遮屏翻页、W2 不受影响） | ✅/❌/⏭️ | `<截图路径、操作记录>` |
| S11 书签增删 ×10（JSON 一致、重开保留） | ✅/❌/⏭️ | `<bookmarks/<sha>.json 片段脱敏>` |
| S17 字幕 Fake cue 中英时序 | ✅/❌/⏭️ | `<cue 时间戳偏差>` |

## 2. 每 5 分钟采样表

| 检查点 | 时间 | PID | TOTAL PSS (KB) | TOTAL RSS (KB) | Java/Native Heap (KB) | gfx Total/Janky/90/95/99 (ms) | 渲染 p50/p95 (ms) | 页/缩略缓存 (MB) | fd 数 | ThermalStatus | thermal_zone 末温（℃） | logcat 要点 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 0 min（基线） | `<>` | `<>` | `<>` | `<>` | `<>` | `<>` | `<>` | `<>` | `<>` | `<>` | `<>` | `<>` |
| 5 min（R1） |  |  |  |  |  |  |  |  |  |  |  |  |
| 10 min（R2） |  |  |  |  |  |  |  |  |  |  |  |  |
| 15 min（R3） |  |  |  |  |  |  |  |  |  |  |  |  |
| 20 min（R4） |  |  |  |  |  |  |  |  |  |  |  |  |
| 25 min（R5） |  |  |  |  |  |  |  |  |  |  |  |  |
| 30 min（R6） |  |  |  |  |  |  |  |  |  |  |  |  |

趋势结论（对照 CHECKLIST §4 判据）：

- PSS：末 10 分钟均值 `<KB>` 相对第 5–10 分钟 `<KB>` 增长 `<百分比>`，判据 < 20%：✅/❌；稳态是否 ≤ 400 MB / 红线 600 MB：✅/❌。
- 帧率：Janky `<百分比>`（< 5%）、90 百分位 `<ms>`（≤ 11.1）、交互稳态 App 帧 `<fps>`（≥ 80）：✅/❌。
- fd：起始 `<>` → R3 百连翻后 `<>` → 结束 `<>`，是否回到基线附近无泄漏：✅/❌。
- 热：有无 THROTTLING/SEVERE/CRITICAL `<>`；末段 thermal_zone 是否趋平 `<>`；佩戴舒适度 `<1–5 分>`：✅/❌。
- 缓存：页池峰值 `<MB>`（≤ 48）、缩略池峰值 `<MB>`（≤ 16）、位图总驻留 `<MB>`（红线 96）：✅/❌。

## 3. 渲染性能样本（p50 / p95，真机闸门目标）

采集方式勾选：`[ ]` 录屏逐帧统计 `[ ]` gfxinfo 分段 `[ ]` 临时 `SlideRender` 纳秒日志 `[ ]` 其他 `<>`。

| 场景 | 样本数 | p50 (ms) | p95 (ms) | max (ms) | 闸门目标 | 结论 |
| --- | --- | --- | --- | --- | --- | --- |
| S18 样片全页（960×540 pt 16:9） | `<>` | `<>` | `<>` | `<>` | p50 ≤ 120 / p95 ≤ 200 | ✅/❌ |
| 12–24 页自有 PDF 全页（宽 ≤1280/1920） | `<>` | `<>` | `<>` | `<>` | p50 ≤ 120 / p95 ≤ 200 | ✅/❌ |
| 36/50 页大 PDF 全页 | `<>` | `<>` | `<>` | `<>` | p50 ≤ 120 / p95 ≤ 200 | ✅/❌ |
| 缩略图（320 宽，RGB_565） | `<>` | `<>` | `<>` | `<>` | p95 ≤ 40 | ✅/❌ |
| W2 下一页预览（360 宽） | `<>` | `<>` | `<>` | `<>` | p95 ≤ 40 | ✅/❌ |
| 缓存未命中翻到全帧（骨架先行） | `<>` | `<>` | `<>` | `<>` | ≤ 250 | ✅/❌ |
| 窗口缩放触发重渲染 | `<>` | `<>` | `<>` | `<>` | 无错位/黑边 | ✅/❌ |

说明：120/200/40/250 ms 是 SPEC §9 的**真机闸门目标，不是已验证承诺**；
若超标，记录已采取的措施（相邻页预取 / 128 px 宽度分档 / 降配置）与复测结果，
并在 §8 写 SPEC 回写项。

## 4. 日志与崩溃证据

- 采样命令：

  ```sh
  adb logcat -d | grep -E "FATAL EXCEPTION|ANR in io.github.boulea7.slidespace|E AndroidRuntime|SlideSpace|PdfDeckRenderer|PageCache|RenderWidth|DeckImporter|JsonAtomic|SlideController" | tail -100
  ```

  关键片段（脱敏，只贴结论行与必要上下文；无则写「无 FATAL/ANR；渲染/存储无错误」）：

  ```
  <粘贴>
  ```

- 原始 dump 存档位置（本机或 `docs/QA/`；**不要提交含完整序列号的原始文件**）：`<路径>`。
- fd / PFD 对比：`/proc/<pid>/fd` 计数与分类计数前后值 `<>`；有无 `ParcelFileDescriptor`/PDF 句柄残留 `<>`。
- ANR / 崩溃弹窗 / 系统杀进程记录：`<无 / 时间点 + 堆栈摘要>`。

## 5. 持久化与恢复演练

| 演练 | 操作 | 预期 | 实测结果 |
| --- | --- | --- | --- |
| force-stop #1 | `adb shell am force-stop io.github.boulea7.slidespace` 后冷启动重开同一 PDF | 续播提示页 = 停止前页码；备注/书签/dwell 保留 | `<>` |
| force-stop #2 | 同上（R6 第二次） | 同上；PID 为新进程但数据完整 | `<>` |
| notes 主文件截断 | debug：`adb shell run-as io.github.boulea7.slidespace` 将 `files/slidespace/notes/<sha>.json` 写坏 | 读回走 `.bak`（RecoveryOutcome.BACKUP），备注非空，可能出现恢复提示 | `<>` |
| 主备双坏 | 同时写坏 `<sha>.json` 与 `<sha>.json.bak` | 生成 `<sha>.json.corrupt-<epoch>` 与 `<sha>.json.bak.corrupt-<epoch>`；空数据重启不崩、有隔离/提示 | `<>` |
| 同字节重导 | 同一 PDF 经 SAF 再导入一次 | `decks/<sha>.pdf` 不新增、库索引仍 8（或当前 deck 数）行、数据键复用 | `<>` |
| 清除全部数据 | 设置 → 清除全部数据 → 确认 | 回 HOME；`files/slidespace/` 重建为 `decks/ notes/ bookmarks/ resume/ dwell/` 五个空目录；缓存归零 | `<>` |

## 6. 输入、多窗与视觉巡检

- 凝视+捏合：计划 `<30+>` 次，命中 `<>`、漏计/误触 `<>`。
- 手柄射线+扳机：计划 `<30+>` 次，命中 `<>`、漂移/无响应 `<>`。
- 物理键盘全流程：✅/❌（键位对照 `docs/KEY_MAPPING.md`）。
- W2 开关累计次数 `<≥30>`；`adb shell dumpsys window | grep -i slidespace` 与
  `adb shell dumpsys activity activities | grep -i slidespace` 前后 WindowContainer/Activity 数：`<恒定/增长>`。
- 返回优先级链（确认卡 → 续播卡 → 设置子窗 → W2 → 无）逐条结果：`<>`。
- 视觉巡检（附截图路径）：无黑边/无近黑填充、主色深青 `#0B534D` 配白字、
  浅色分隔线、白色半透明 veil、无标签重叠/半切、CJK 无行首闭标点、
  白色玻璃在转头时无闪烁重影：✅/❌。

## 7. JVM 确定性 soak 与仓库门禁（代码侧，随提交记录）

- Soak 命令：

  ```sh
  export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
  export ANDROID_HOME="$HOME/Library/Android/sdk"
  ./gradlew --offline :app:testDebugUnitTest --tests "io.github.boulea7.slidespace.state.SoakSimulationTest"
  ```

- 结果：`<通过/失败>`；`SOAK_SUMMARY` 原样粘贴（来自
  `app/build/test-results/testDebugUnitTest/TEST-io.github.boulea7.slidespace.state.SoakSimulationTest.xml`）：

  ```
  <粘贴 SOAK_SUMMARY 行；WP10 基线为 seed=20261204 ticks=2700 双跑 actionHash 相等>
  ```

- 全量矩阵：`testDebugUnitTest` `<类/测试数、0 失败>`；`assembleDebug` /
  `assembleRelease` / `assembleDebugAndroidTest` `<结果>`；
  `vibelab_check.py` `<PASS/FAIL 数>`；`check_assets.py` `<OK>`；
  `spatial-lint --strict` `<error/warning 数>`；Python unittest/py_compile `<>`；
  三个 `scripts/*.sh` `<>`。
- CI 运行链接（如已推送分支；本 Agent 不配置 remote/push）：`<URL 或本地矩阵记录>`。

## 8. 缺陷清单与 SPEC 回写

| # | 严重度（阻断/重要/一般） | 轮次/时间点 | 复现步骤 | 现象 | 归属代码位置 | 处理 / 修复提交 |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | `<>` | `<>` | `<>` | `<>` | `<文件/类>` | `<>` |
| 2 |  |  |  |  |  |  |

SPEC 回写项（实测与 SPEC §9/§10 目标不一致处，逐条给出建议）：

1. 渲染闸门：`<p50/p95 实测 vs 120/200/40/250；是否调整预算或增加预取>`。
2. 内存/帧率/热：`<PSS/fd/gfx/thermal 实测 vs 判据；是否修订 SPEC 数值>`。
3. 流程/范围：`<P0 切口内是否有 SPEC 未覆盖的真机问题；P1 追加轮结果>`。
4. 工具/ instrumentation：`<PdfDeckRenderer 是否需要保留正式耗时日志 Tag>`。

## 9. 结论

- `SOAK_CHECKLIST.md` §4 十项通过判据逐项：`<全部满足 / 第 N 项不通过：说明>`。
- 30 分钟 R1–R6 是否完成且证据齐全：`<是 / 否（缺哪轮/哪项采样）>`。
- 是否允许进入赛事提交与路演录制：`<是 / 否（需修复后重跑完整 30 分钟）>`。
- 路演实录素材：`<视频文件路径、15 s 钩子是否录制、画面是否仅含 SlideSpace 自身界面与原创样片>`。
- 报告归档：本文件复制为 `docs/soak-slidespace-<YYYYMMDD>.md`（公开仓仅提交脱敏版；
  含序列号的原始 dump 留在本机 `docs/QA/` 或用户私有存储）。

---

*本模板不含任何真实序列号 / 账号 / 内网地址；填写后如含设备标识或可识别信息，请先脱敏再纳入公开仓。*

# Asset Credits / 素材致谢 — SlideSpace

Every visual asset shipped in or published for SlideSpace is either original
code-generated artwork, a deterministic render of the project's own Compose
trees, or tooling output under a permissive license. No third-party courseware,
store screenshots, competitor imagery, icon packs, emoji glyphs or packaged
fonts are included. The clean-room IP gate (`scripts/check-ip-gate.sh`) enforces
the banned-vocabulary rule outside the `docs/` analysis whitelist.

The machine-checkable one-to-one ledger below is verified by
`tools/check_assets.py` (stdlib only): every path in the table must exist with
the contracted dimensions and size limit, and every generated media file in
the monitored output globs must appear in this table.

## Generated media ledger (WP9, MIT, Copyright (c) 2026 Boulea7)

All raster media in this table is produced by the repository's own Pillow
pipelines (`tools/make_app_icons.py`, `tools/make_store_assets.py`) from
original vector primitives or from the committed Roborazzi frames in
`store/screens/`. The pipelines are deterministic and re-runnable; Pillow is a
build-time/authoring dependency only and is not part of the Android APK.

| 仓内路径 (repo path) | 规格 | 生产者 | 许可 / 说明 |
| --- | --- | --- | --- |
| `app/src/main/res/drawable-nodpi/icon_3d_layer_0.png` | 1024×1024 PNG, opaque | `tools/make_app_icons.py` | MIT 原创 R1001 layer_0：白→冷灰渐变 + `#12B5AC` 光池，每像素 alpha=255 |
| `app/src/main/res/drawable-nodpi/icon_3d_layer_1.png` | 1024×1024 PNG | `tools/make_app_icons.py` | MIT 原创 R1001 layer_1：纯白液体玻璃 16:9 课件卡、渐变反光边、浅投影 |
| `app/src/main/res/drawable-nodpi/icon_3d_layer_2.png` | 1024×1024 PNG (alpha) | `tools/make_app_icons.py` | MIT 原创 R1001 layer_2：青激光点 + 双翻页箭头 + 聚光圆环，对卡四边留白 ≥12% |
| `app/src/main/res/drawable-nodpi/icon_3d_sdf_0.png` | 1024×1024 PNG | `tools/make_app_icons.py` | MIT 灰度深度/SDF 掩码（mark 层） |
| `app/src/main/res/drawable-nodpi/icon_3d_sdf_1.png` | 1024×1024 PNG | `tools/make_app_icons.py` | MIT 灰度深度/SDF 掩码（card 层） |
| `app/src/main/res/drawable-nodpi/icon_3d_sdf_2.png` | 1024×1024 PNG | `tools/make_app_icons.py` | MIT 灰度深度/SDF 掩码（background 层） |
| `app/src/main/res/drawable/icon_3d_layer_0.png` | 1024×1024 PNG | `tools/make_app_icons.py` | 与 nodpi 正本字节一致的镜像，供 Vibe Lab  starter `make_icon.py --check`（该检查固定扫描 `res/drawable/`） |
| `app/src/main/res/drawable/icon_3d_layer_1.png` | 1024×1024 PNG | `tools/make_app_icons.py` | 同上镜像 |
| `app/src/main/res/drawable/icon_3d_layer_2.png` | 1024×1024 PNG | `tools/make_app_icons.py` | 同上镜像 |
| `app/src/main/res/drawable/icon_3d_sdf_0.png` | 1024×1024 PNG | `tools/make_app_icons.py` | 同上镜像 |
| `app/src/main/res/drawable/icon_3d_sdf_1.png` | 1024×1024 PNG | `tools/make_app_icons.py` | 同上镜像 |
| `app/src/main/res/drawable/icon_3d_sdf_2.png` | 1024×1024 PNG | `tools/make_app_icons.py` | 同上镜像 |
| `app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png` | 192×192 PNG | `tools/make_app_icons.py` | MIT 扁平合成启动器图标，AndroidManifest `android:icon` 引用 |
| `store/icon-1024.png` | 1024×1024 PNG (≤4 MiB) | `tools/make_app_icons.py` | MIT 商店图标 PNG 母版 |
| `store/icon-1024.jpg` | 1024×1024 JPEG (≤4 MiB) | `tools/make_app_icons.py` | MIT 商店图标 JPEG（`vibelab.yaml` `app.icon`） |
| `store/detail-1.jpg` | 2560×1440 JPEG (≤5 MiB) | `tools/make_store_assets.py` | MIT 详情图 01 首页课件库，源帧 `store/screens/real-audience-home-zh.png` |
| `store/detail-2.jpg` | 2560×1440 JPEG (≤5 MiB) | `tools/make_store_assets.py` | MIT 详情图 02 W1 观众窗四通道翻页，源帧 `real-window-audience-zh.png` |
| `store/detail-3.jpg` | 2560×1440 JPEG (≤5 MiB) | `tools/make_store_assets.py` | MIT 详情图 03 W2 演讲者窗工作台，源帧 `real-window-presenter-zh.png` |
| `store/detail-4.jpg` | 2560×1440 JPEG (≤5 MiB) | `tools/make_store_assets.py` | MIT 详情图 04 激光/聚光，源帧 `real-window-audience-en.png` |
| `store/detail-5.jpg` | 2560×1440 JPEG (≤5 MiB) | `tools/make_store_assets.py` | MIT 详情图 05 设置中英双语与零权限，源帧 `real-leaf-settings-zh.png` / `real-leaf-settings-en.png` |
| `store/poster-2560x1440.jpg` | 2560×1440 JPEG (≤5 MiB) | `tools/make_store_assets.py` | MIT 宽幅海报：标题「空间课件 双窗开讲」+ W1 激光/聚光 + W2 小窗拼贴 |
| `store/square-poster-1024.jpg` | 1024×1024 JPEG (≤5 MiB) | `tools/make_store_assets.py` | MIT 方形海报：R1001 玻璃卡 + 原创 mark 锁版 |

The R1001 contract is verified with the Vibe Lab starter checker
(`vibelab-starter/tools/make_icon.py --check`): `FAIL=0 WARN=0`, layer_0
inscribed-circle alpha is 255 everywhere, and the front mark keeps ≥12% padding
on every side of the glass card.

## Real Compose screenshot frames (`store/screens/`)

The `store/screens/` directory holds 53 committed PNG frames at WP9/S10: 49
`real-*.png` deterministic Roborazzi/Robolectric renders of SlideSpace's OWN
plain Compose leaf trees and screens, plus 4 WP1 `shell-*.png` window-shell
gates. They are produced by `./gradlew --offline :app:recordStoreScreens` with
`store.screens.dir=store/screens`. They include the WP1–WP8 window/leaf frames
and the WP9 `real-laser-*` (15 corner/colour pixel-gate frames),
`real-spotlight-r014/r025`, `real-leaf-*` token/UiKit/Confirm/Timer/Settings
sheets and `real-window-audience/presenter-zh/en` bilingual window frames, plus
the S10 blank-veil pair `real-window-audience-veil-zh.png` (risk acknowledged:
lower-middle non-interactive hint pill and the selected solid BrandInk veil
button) and `real-audience-veil-risk-zh.png` (first-use centered GlassStrong
risk card with the acknowledge button). Every frame is an original rendering of
the project's own UI code and tokens; no device screenshot, no third-party image
and no competitor material is used.
The plain `testDebugUnitTest` task writes the same frames under
`app/build/store-screens/` and runs pixel assertions on the WP9 canvas frames.

## In-app vector glyphs and sample content

- All interface icons (open PDF/image, laser, spotlight, blank veil, bookmark,
  timer, settings, language, navigation, trash, etc.) are original
  `ImageVector` builders centralized in
  `app/src/main/kotlin/io/github/boulea7/slidespace/ui/components/SlideIcons.kt`;
  no icon pack, emoji glyph or third-party vector set is bundled.
- The S18 built-in sample deck (`《10 分钟学会空间课件》`, 11 bilingual pages,
  `SampleDeckContent.PAGE_COUNT = 11` locked by `SampleDeckContentTest` to the
  10–12 page range) is generated by `SampleDeckContent.kt` (JVM-tested content)
  and, for the androidTest compile-checked path, `SamplePdfBuilder.kt` using
  deterministic PDF primitives at 960×540 pt. It is original MIT content.
- The application uses the PICO/Android system sans-serif; no font file is
  packaged in the APK.

## Tooling provenance and licenses

- `tools/make_app_icons.py`, `tools/make_store_assets.py`,
  `tools/check_assets.py` are original MIT tooling for SlideSpace
  (Copyright (c) 2026 Boulea7). Their pipeline structure (Pillow layer
  composition, JPEG quality loop, contain-fit screen framing, stdlib ledger
  gate) is adapted from the matrix sibling project `musicspace-xr`
  (MIT, Copyright (c) 2026 Boulea7); the artwork, palette, geometry and copy
  are original to SlideSpace.
- `app/src/main/kotlin/io/github/boulea7/slidespace/spatial/SpatialHapticFeedback.kt`
  adapts the MIT `SpatialHapticFeedback.kt` helper from `musicspace-xr`
  (Copyright (c) 2026 Boulea7, SPDX-License-Identifier: MIT), keeping the MIT
  header and adding the SlideSpace cue table and the `HapticPort` bridge.
- `tools/spatial-lint/` is vendored zero-dependency Node lint tooling from the
  matrix/PICO kit workflow; see `tools/spatial-lint/PROVENANCE.md` and its
  README.
- `tools/vibelab_check.py`, `tools/vibelab_rules.json` and
  `tools/test_vibelab_check.py` are vendored from the local `vibelab-starter`
  checker (MIT).
- `scripts/check-ip-gate.sh`, `scripts/zero-leak-audit.sh` and
  `scripts/verify-licenses.sh` are adapted from the matrix sibling
  repositories (MIT).
- Full third-party license list: `THIRD_PARTY_NOTICES.md` (repository root) and
  the in-app asset `app/src/main/assets/legal/third_party.md` carry the same
  list; `app/src/main/assets/legal/MIT.txt` is the project license text.

## Fonts used by the authoring pipelines (tooling only, not packaged)

The Pillow pipelines render CJK marketing text with system fonts present on
the authoring machine — macOS PingFang / Hiragino Sans GB / STHeiti, or Noto
Sans CJK if installed on Linux. These fonts are invoked at build-asset time
only; no font binary is copied into the repository or the APK, and the shipped
application renders text with the PICO OS system font.

## No third-party content

The clean-room rules in the SlideSpace SPEC forbid copying any competitor
application's code, assets, icons, copy or names. Product code, resources and
store text contain no third-party/competitor names; `docs/` is the analysis
whitelist. The IP gate and the zero-leak audit run in CI and locally before
each package commit.

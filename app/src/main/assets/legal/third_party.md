# Third-Party Notices / 第三方许可台账 — SlideSpace

SlideSpace (`io.github.boulea7.slidespace`, launcher label **空间课件 SlideSpace**)
is licensed under the MIT License, Copyright (c) 2026 Boulea7. This file is the
honest ledger of third-party components and copied/adapted matrix tooling used
by the repository. The in-app legal reader
(`app/src/main/assets/legal/third_party.md`) carries the same list plus
`MIT.txt` and `privacy.md`.

## Runtime / build dependencies

| Component | Version | Use | License |
| --- | --- | --- | --- |
| Kotlin Gradle plugin / Kotlin stdlib | 2.1.20 | Language and Compose compiler plugin | Apache License 2.0 |
| Android Gradle Plugin | 8.13.2 | Build system | Apache License 2.0 |
| Gradle wrapper | 8.13 | Build wrapper (distribution from services.gradle.org) | Apache License 2.0 |
| AndroidX core-ktx | 1.13.0 | Android Kotlin extensions | Apache License 2.0 |
| AndroidX annotation | 1.7.0 | Annotations | Apache License 2.0 |
| AndroidX appcompat | 1.6.1 | AppCompat base (SpatialLaunchActivity host chain) | Apache License 2.0 |
| PICO Spatial SDK BOM | 6.3.4 | Spatial Compose windows, PicoTheme, controller haptics, `SpatialLaunchActivity` | PICO Developer Platform Agreement / proprietary EULA (not OSI). AARs are fetched at build time from the Volcengine/PICO Maven repository (`https://artifact.bytedance.com/repository/Volcengine`); no AAR is committed to this repository (`*.aar` is git-ignored) and no binary is redistributed. A PICO developer account / accepted SDK license is required to build the Spatial targets. |
| Android platform APIs (`android.graphics.pdf.PdfRenderer`, `PdfDocument`, SAF, `BitmapFactory`, `org.json`, `android.window.OnBackInvokedCallback`) | compile/target SDK 35, min SDK 32 | PDF rendering, sample PDF generation, document access, JSON, back dispatch | Android SDK license; AOSP platform code Apache License 2.0 |

The app declares **zero `<uses-permission>` and no `INTERNET`**. It uses no
network library, no analytics/crash/ads SDK, no NDK/CMake native library and no
copyleft runtime dependency.

## Test-only dependencies (never packaged into the APK)

| Component | Version | Use | License |
| --- | --- | --- | --- |
| JUnit | 4.13.2 | JVM unit tests | Eclipse Public License 1.0 (test scope only; not distributed in the APK) |
| org.json:json | 20240303 | Real JSON implementation for JVM tests (runtime uses the platform `org.json`) | JSON License (Public Domain-style) |
| Roborazzi / roborazzi-compose | 1.49.0 | JVM Compose screenshot capture | MIT License |
| Robolectric | 4.18.1 | Android framework + NATIVE graphics for screenshot tests | MIT License |
| AndroidX test core / ext-junit / runner | 1.6.1 / 1.3.0 / 1.7.0 | Instrumented test scaffolding (`assembleDebugAndroidTest`) | Apache License 2.0 |

## Authoring-only Python tooling (not part of the APK)

| Component | Version range | Use | License |
| --- | --- | --- | --- |
| Pillow (Pillow/PIL) | 10+ (verified with 13.0.0 in the local asset venv) | `tools/make_app_icons.py` and `tools/make_store_assets.py` raster composition (gradients, masks, blur, JPEG export) | Historical Permission Notice and Disclaimer (HPND, MIT-style) |
| PyYAML | 6.x (CI only) | `tools/vibelab_check.py` reads `vibelab.yaml` | MIT License |

These Python packages run only on the authoring/CI machine to generate or
validate store media and the submission manifest; they are never declared as
Android dependencies and no Python code or image tooling ships inside the APK.
The asset scripts also run under `uv run --no-project --with pillow` without a
committed virtualenv.

## Copied / adapted tooling and code from the matrix and starter repositories (MIT)

All matrix sibling projects referenced here are the publisher's own
Boulea7 repositories under the MIT License, Copyright (c) 2026 Boulea7.

- `app/src/main/kotlin/io/github/boulea7/slidespace/spatial/SpatialHapticFeedback.kt`
  — adapted from the MIT `SpatialHapticFeedback.kt` helper in `musicspace-xr`:
  the `ZeroHoverBuzzHapticConfiguration` (hover/press/step/none all `None`) is
  kept with its MIT header and copyright; the SlideSpace-specific
  `SlideSpatialHaptics` cue table (flip 32/220/12 ms, laserLock 40/180/18 ms,
  overtime 60/120/24 ms, importDone 32/220/14 ms), the `HapticPort` bridge and
  the composition-bound controller haptic provider are original SlideSpace code.
- `tools/make_app_icons.py` — original SlideSpace R1001/icon pipeline whose
  Pillow layer-composition, margin self-check and JPEG quality-loop structure is
  adapted from `musicspace-xr/tools/make_app_icons.py` (MIT); all artwork,
  geometry, palette and copy are original to SlideSpace.
- `tools/make_store_assets.py` — original SlideSpace store-detail/poster
  composer adapted in structure from `musicspace-xr/tools/make_store_assets.py`
  (MIT); it composites only SlideSpace's own Roborazzi frames and original
  vector glyphs.
- `tools/check_assets.py` — stdlib ledger gate in the pattern of the matrix
  `photospace-xr/tools/check_assets.py` (MIT), rewritten for the SlideSpace
  generated-media ledger.
- `tools/vibelab_check.py`, `tools/vibelab_rules.json`, `tools/test_vibelab_check.py`
  — Vibe Lab submission checker and its stdlib unittest suite, copied from the
  local `vibelab-starter` tooling (MIT). The product-repo-specific starter
  manifest test is guarded to skip outside the Hello Space template, matching
  the matrix sibling repositories.
- `tools/spatial-lint/` — zero-dependency Node spatial UI/ergonomics linter
  (CE-001..CE-016, SP-ERG, SP-ANDROID, SP-PXRC-R1001 rules), copied from the
  matrix reference application tooling (MIT; see `tools/spatial-lint/PROVENANCE.md`).
- `scripts/check-ip-gate.sh`, `scripts/zero-leak-audit.sh`, `scripts/verify-licenses.sh`
  — gate scripts adapted from the matrix sibling apps (MIT).
- The Gradle wrapper jar/properties and Gradle/AGP/Kotlin version catalog follow
  the verified matrix baseline (`wordspace-xr` / `musicspace-xr`).

## Assets and content

- The PXRC-R1001 three-layer icon set (`app/src/main/res/drawable-nodpi/icon_3d_layer_0..2.png`
  and `icon_3d_sdf_0..2.png`, with a byte-identical mirror in
  `app/src/main/res/drawable/` for the starter checker), the
  `mipmap-xxxhdpi/ic_spatial_launcher.png` launcher icon, `store/icon-1024.png/.jpg`,
  the five `store/detail-1..5.jpg` frames and the two marketing posters are
  original SlideSpace code-generated art produced by the MIT pipelines listed
  above. The WP1 `tools/gen_placeholder_icons.py` stdlib generator remains in
  the repository as the deterministic scaffold used before the WP9 pipeline.
- Every `store/screens/real-*.png` frame is a deterministic Roborazzi/Robolectric
  render of SlideSpace's own Compose trees and tokens; no device screenshot or
  third-party image is used.
- All in-app interface glyphs are original `ImageVector` builders in
  `SlideIcons.kt`; the built-in sample deck (`SampleDeckContent.kt` /
  `SamplePdfBuilder.kt`) is original MIT courseware.
- No third-party courseware, PDF, image, icon pack, emoji set, audio or video is
  bundled. The asset pipelines render CJK text with system fonts available on
  the authoring machine (macOS PingFang / Hiragino Sans GB / STHeiti, or Noto
  Sans CJK when installed on Linux). No font binary is copied into the
  repository or the APK; the application renders with the PICO OS system font.

## License texts

The MIT license text for SlideSpace itself is in `LICENSE` and
`app/src/main/assets/legal/MIT.txt`. Third-party license texts for the
AndroidX / Kotlin / Gradle / Pillow components are distributed with those
artifacts. The adapted MIT tooling and helper above retain their original
Copyright (c) 2026 Boulea7 notices and SPDX-License-Identifier: MIT headers.

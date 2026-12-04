# 空间课件 SlideSpace

**SlideSpace** is a fully offline, MIT-licensed PICO Space Pro spatial slide
player built with Kotlin Spatial Compose (PICO Spatial SDK 6.3.4). It opens
PDF courseware from the system file picker or a share intent, projects it on a
pure-white liquid-glass 16:9 Audience window, and gives the speaker a second
Presenter window with current/next page, notes, per-page timer and thumbnail
strip. Every action has a keyboard and controller fallback; the UI is bilingual
(简体中文 / English) through one string table.

- Package: `io.github.boulea7.slidespace`
- Launcher label: **空间课件 SlideSpace**
- License: [MIT](LICENSE), Copyright (c) 2026 Boulea7
- Repository: <https://github.com/Boulea7/slidespace-xr>
- Privacy policy: <https://github.com/Boulea7/slidespace-xr/blob/main/PRIVACY.md>
- Issues / contact: <https://github.com/Boulea7/slidespace-xr/issues>

## Privacy and permissions

The manifest declares **zero `<uses-permission>` and no `INTERNET`**. There is
no account, analytics, advertising or crash SDK. Imported PDFs are copied into
the app-private `filesDir/slidespace/decks/`; notes, bookmarks, resume position
and dwell statistics are local atomic JSON keyed by the deck SHA-256 (with
`.bak` recovery). Original files are never modified or deleted. See
[PRIVACY.md](PRIVACY.md) (bilingual).

## Window plan

| Surface | Container id | Size | Role |
| --- | --- | --- | --- |
| W1 Audience | Manifest `MainPlanarWindow` (logical id `audience`) | 1280×720 dp default, min 960×540 | White 16:9 canvas, flip hot zones, laser/spotlight canvases, status bar |
| W2 Presenter | `presenter` (`WindowContainer`, Automatic resize) | 1000×760 dp | Current page, next thumb, notes editor, timer, thumbnail strip |
| Settings | native `Subwindow(Placement.Right)` | 380 dp | Language, laser colour, spotlight radius, timer target, clear all data |

The P0 manifest registers `ACTION_VIEW`/`ACTION_SEND` filters for
`application/pdf` only. The picture MIME ingress (multi-select / folder tree,
feature S02) is deliberately added with that P1 work package so no
half-finished entry ships.

## Scope and roadmap

The implementation follows the frozen SlideSpace SPEC work packages WP1–WP10.

**P0 (12 features, China contest slice):** S01 PDF open · S03 import copy +
SHA-256 library · S04 W1 canvas + four-channel paging · S05 W2 presenter ·
S06 notes atomic persistence · S07 timer + per-page dwell · S08 laser /
spotlight via `PointerMath` · S09 thumbnail strip jump · S12 resume position ·
S14 settings subwindow · S16 zh/en string parity · S18 code-generated original
sample deck.

**P1 (six features, later line):** S02 image multi-select/folder · S10 white
veil · S11 bookmarks · S13 recent deck home · S15 three-step onboarding ·
S17 subtitle strip with local fake source (real network transcription
deferred).

**Explicitly deferred / out of scope:** PPTX/Keynote import (export to PDF in
PowerPoint/WPS/Keynote first; a host-side LibreOffice conversion is evaluated
later and never bundled into the APK), 3D model explosion, cloud sync, online
sharing, persistent ink annotation, real-device render latency numbers and the
headset 30-minute soak report (run by the device owner; the repository ships
the deterministic 45-minute JVM soak simulation and the soak checklist).

## Repository layout

```
app/src/main/kotlin/io/github/boulea7/slidespace/
  SlideApplication.kt        # process entry, container + lifecycle flush, window graph launch
  platform/                  # SlideActivity (SpatialLaunchActivity + back callback), SlideAppContainer/Singleton
  ui/SlideRoot.kt            # surface ids, SlideTextDensity, Audience/Presenter shell trees, slideSpaceApp graph
  tokens/SlideTokens.kt      # pure-white liquid-glass tokens + slideGlassSurface/slideHitTarget
  i18n/SlideStrings.kt       # AppLanguage, SlideCopy zh/en skeleton, SlideI18n StateFlow
  spatial/                    # ZeroHoverBuzz haptic configuration (haptic port in WP9)
  domain/                    # WP2 pure-Kotlin kernel (no Android imports)
  app/input/SlideKeyRouter.kt# WP2 frozen physical-key arbitration
app/src/test/kotlin/...      # JVM unit tests + Roborazzi screenshot tests
app/src/androidTest/kotlin/… # instrumented tests (compile-gated here, run on device later)
app/src/main/res/            # strings (zh default / en / zh-rCN), R1001 icon arrays + generated PNGs
app/src/main/assets/legal/   # privacy.md + MIT.txt
tools/                       # vibelab checker trio, spatial-lint, gen_placeholder_icons.py
scripts/                     # check-ip-gate.sh, zero-leak-audit.sh, verify-licenses.sh
.github/workflows/ci.yml     # JDK 21 + Android SDK 35, unit tests, debug APK, lint, Python tests, gates
```

## Build and test

Requirements: JDK 21 (Temurin), Android SDK with platform 35 and build-tools
35.0.0, Gradle 8.13 wrapper (the wrapper jar/properties are committed). The
PICO Spatial SDK artifacts resolve from the configured Google/Maven Central/
Gradle Plugin Portal and the Volcengine PICO Maven mirror; an offline cache
with the matrix dependencies works with `--offline`.

```sh
# Point at the local toolchains (use $HOME, never machine-specific paths in committed files)
export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"

# JVM unit tests + debug APK (the WP1/WP2 acceptance command)
./gradlew --offline testDebugUnitTest assembleDebug

# Compile the instrumented test APK
./gradlew --offline :app:assembleDebugAndroidTest

# Render the Roborazzi shell screenshots into store/screens/
./gradlew --offline :app:recordStoreScreens

# Static gates
node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .
python3 -I -m unittest discover -s tools
bash scripts/check-ip-gate.sh
bash scripts/zero-leak-audit.sh
bash scripts/verify-licenses.sh
python3 -I tools/gen_placeholder_icons.py   # regenerate deterministic WP1 icons
```

`local.properties` (git-ignored) only needs `sdk.dir=<your Android SDK path>`.

## Testing philosophy

- The domain kernel and key router are pure Kotlin with injected clocks and
  numeric/behavioral assertions; `DomainPurityTest` scans `domain/` for Android
  imports.
- Manifest and token contracts are source-level JVM tests that do not depend on
  git identity, remotes or a fresh-checkout machine state.
- Roborazzi renders only the plain inner Compose trees of the two windows and
  leaf composables (never the Spatial containers); every produced PNG is opened
  and checked for clipping, overlap, black borders and CJK punctuation rules.
- `PdfDocument`/`PdfRenderer` cannot run on the plain JVM: the deterministic
  SamplePdfBuilder check is an `androidTest` compile-checked class, while JVM
  tests cover `SampleDeckContent` data only.

## Contributing

Issues and pull requests are welcome at
<https://github.com/Boulea7/slidespace-xr/issues>. Commit messages use
`feat:`, `fix:`, `test:`, `docs:`, `chore:` prefixes and carry no trailer
lines. By contributing you agree your contributions are licensed under the MIT
License.

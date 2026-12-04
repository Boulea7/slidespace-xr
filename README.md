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
headset soak report (run by the device owner; the repository ships the
deterministic 45-minute JVM soak simulation `SoakSimulationTest` and the device
checklist `docs/SOAK_CHECKLIST.md` with the report template).

## Work-package status

| Package | Deliverable | Status |
| --- | --- | --- |
| WP1 | Engineering shell, manifest, dual windows, R1001 scaffold icons | Done |
| WP2 | Pure-Kotlin domain kernel, pointer math, key router, dwell timer | Done |
| WP3 | Real stores: atomic JSON, DeckLibrary, SHA-256 hash copies/dedup | Done |
| WP4 | Production `SlideController` + intents/reduce + port bundle | Done |
| WP5 | PDF import pipeline + deterministic sample deck/PDF | Done |
| WP6 | Audience W1 canvas, paging, thumbnails, resume | Done |
| WP7 | Presenter W2: notes, timer, thumb strip, settings subwindow | Done |
| WP8 | i18n parity, legal bundle, screenshot suite, gates, CI baseline | Done |
| WP9 | Laser/Spotlight canvases, controller haptics/ray adapter, full pixel-gated screenshot set, R1001 + store asset pipelines, vibelab/CI | Done |
| WP10 | Seeded 2700-tick soak simulation (dual-run hash equality) + R1–R6 device checklist/template + final matrix | Done |

Each package lands as trailer-free conventional commits (`feat:`, `test:`,
`docs:`, `chore:`); no remote, tag or push is configured by the build agent.

## Repository layout

```
app/src/main/kotlin/io/github/boulea7/slidespace/
  SlideApplication.kt        # process entry, container + lifecycle flush, window graph launch
  platform/                  # SlideActivity (SpatialLaunchActivity + back callback), SlideAppContainer/Singleton
  ui/SlideRoot.kt            # surface ids, SlideTextDensity, haptic bridge attach, Audience/Presenter shell trees
  tokens/SlideTokens.kt      # pure-white liquid-glass tokens + slideGlassSurface/slideHitTarget
  i18n/                      # AppLanguage, SlideCopy zh/en, SlideI18n StateFlow
  spatial/                   # ZeroHoverBuzz configuration + SlideSpatialHaptics/HapticPort bridge (WP9)
  ui/audience/               # SlideCanvas, LaserCanvas, SpotlightCanvas, ControllerRayMapping (WP9)
  ui/presenter/              # PresenterScreen, TimerCard, notes, thumb strip
  ui/settings/               # SettingsSubwindowContent + legal/repository entries
  domain/                    # pure-Kotlin kernel (no Android imports)
  state/                     # SlideController, SlideIntent/reduce, stores, cache ledger, debouncer, clock
  app/input/                 # SlideKeyRouter + SlideKeyBridge physical-key arbitration
app/src/test/kotlin/...      # JVM unit tests + Roborazzi screenshot/pixel tests + SoakSimulationTest
app/src/androidTest/kotlin/… # instrumented tests (compile-gated here, run on device later)
app/src/main/res/            # strings (zh default / en / zh-rCN), R1001 arrays, drawable-nodpi + drawable layers, mipmap launcher
app/src/main/assets/legal/   # privacy.md + MIT.txt + third_party.md
store/screens/               # committed real-*.png Roborazzi frames (recordStoreScreens output)
store/                       # icon-1024.png/.jpg, detail-1..5.jpg, posters (generated, ledger-checked)
docs/                        # SPEC-adjacent analysis whitelist, SOAK_CHECKLIST.md, soak report template, KEY_MAPPING.md
tools/                       # make_app_icons.py, make_store_assets.py, check_assets.py, vibelab checker trio, spatial-lint
scripts/                     # check-ip-gate.sh, zero-leak-audit.sh, verify-licenses.sh
.github/workflows/ci.yml     # JDK 21 + Android SDK 35, four Gradle tasks, spatial-lint, vibelab/Python, gates
```

## Build and test

Requirements: JDK 21 (Temurin), Android SDK with platform 35 and build-tools
35.0.0, Gradle 8.13 wrapper (the wrapper jar/properties are committed). The
PICO Spatial SDK artifacts resolve from the configured Google/Maven Central/
Gradle Plugin Portal and the Volcengine PICO Maven mirror; an offline cache
with the matrix dependencies works with `--offline`.

```sh
# Point at the local toolchains (use $HOME; committed files never contain machine paths)
export JAVA_HOME="$HOME/.local/share/mise/installs/java/temurin-21"
export ANDROID_HOME="$HOME/Library/Android/sdk"

# Full WP9/WP10 acceptance matrix (offline)
./gradlew --offline testDebugUnitTest assembleDebug assembleRelease assembleDebugAndroidTest

# Targeted deterministic 45-minute soak (two seeds, dual-run hash equality)
./gradlew --offline :app:testDebugUnitTest --tests "io.github.boulea7.slidespace.state.SoakSimulationTest"

# Render the Roborazzi frames (incl. WP9 canvas pixel gates) into store/screens/
./gradlew --offline :app:recordStoreScreens

# Spatial UI lint (strict: 0 errors / 0 warnings)
node tools/spatial-lint/cli.mjs --strict --ignore tools/spatial-lint/test .

# Python tool tests + byte-compile
python3 -I -m unittest discover -s tools
python3 -m py_compile tools/*.py

# Submission manifest checker (needs pyyaml + pillow; or `uv run --with pyyaml --with pillow`)
python3 -I tools/vibelab_check.py .

# Shell gates (the license gate first exports the runtime dependency list)
./gradlew --offline :app:dependencies --configuration debugRuntimeClasspath > app/build/deps.txt
bash scripts/check-ip-gate.sh
bash scripts/zero-leak-audit.sh
bash scripts/verify-licenses.sh
```

`local.properties` (git-ignored) only needs `sdk.dir=<your Android SDK path>`.

## Store icons and marketing assets

All store/R1001 raster media is generated by committed Pillow pipelines (Pillow
is an authoring-only dependency, never part of the APK):

```sh
# R1001 six layers + SDF masks (drawable-nodpi canonical + drawable mirror),
# 192px mipmap launcher, store/icon-1024.png/.jpg and brand vector posters
uv run --no-project --with pillow python3 -I tools/make_app_icons.py

# Five 2560x1440 detail JPGs + screenshot-hero wide/square posters from store/screens/
uv run --no-project --with pillow python3 -I tools/make_store_assets.py

# One-to-one ledger gate: ASSET_CREDITS.md <-> generated media specs
python3 -I tools/check_assets.py

# Official R1001 contract checker from the Vibe Lab starter checkout
VIBELAB_STARTER=/path/to/vibelab-starter \
  python3 -I "$VIBELAB_STARTER/tools/make_icon.py" --root "$PWD" --check
```

The last command must print `check summary: FAIL=0 WARN=0`; the pipeline
self-measures the front-mark margin (≥12% on every side of the glass card) and
the checker independently verifies layer_0 inscribed-circle alpha 255 and the
margin contract. The asset ledger (`tools/check_assets.py`) verifies 22
registered outputs (12 R1001 layer/mask PNGs in the two resource folders, the
192px launcher, the two store icons, five detail JPGs and two posters) against
`ASSET_CREDITS.md` and scans for unregistered media.

## Testing philosophy

- The domain kernel and key router are pure Kotlin with injected clocks and
  numeric/behavioral assertions; `DomainPurityTest` scans `domain/` for Android
  imports.
- Manifest and token contracts are source-level JVM tests that do not depend on
  git identity, remotes or a fresh-checkout machine state.
- Roborazzi renders only the plain inner Compose trees of the two windows and
  leaf composables (never the Spatial containers); every produced PNG is opened
  and checked for clipping, overlap, black borders and CJK punctuation rules.
  The WP9 canvas suites additionally decode the PNGs with a dependency-free
  probe and assert exact token-colour hits for the 15 laser corner/colour frames
  and the spotlight dim/brightness/no-pure-black contract.
- `SoakSimulationTest` drives the production `SlideController` with real stores
  and deterministic byte fixtures for 2700 one-second ticks (45 simulated
  minutes) under two seeds; the normalized action log and counts must hash
  identically across runs, and every tick checks index validity, bookmark JSON
  parity and the 48/16 MB cache byte budgets.
- `PdfDocument`/`PdfRenderer` cannot run on the plain JVM: the deterministic
  SamplePdfBuilder check is an `androidTest` compile-checked class, while JVM
  tests cover `SampleDeckContent` data only.

## Contributing

Issues and pull requests are welcome at
<https://github.com/Boulea7/slidespace-xr/issues>. Commit messages use
`feat:`, `fix:`, `test:`, `docs:`, `chore:` prefixes and carry no trailer
lines. By contributing you agree your contributions are licensed under the MIT
License.

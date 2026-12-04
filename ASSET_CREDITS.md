# Asset Credits / 素材致谢 — SlideSpace

Every visual asset in this repository is either original code-generated art or
platform/tooling output under a permissive license. No third-party courseware,
store screenshots, competitor imagery, icon packs, fonts in the APK, audio or
video is included.

## Original assets (MIT, Copyright (c) 2026 Boulea7)

| Asset | Produced by | Notes |
| --- | --- | --- |
| `app/src/main/res/drawable-nodpi/icon_3d_layer_0.png` … `icon_3d_layer_2.png` (1024×1024) | `tools/gen_placeholder_icons.py` (pure Python stdlib `zlib`/`struct`, deterministic) | WP1 scaffold R1001 three-layer placeholder: opaque white-to-cool-gray background with brand-teal light pool; white liquid-glass 16:9 card; original mark (cyan spotlight ring, brand-ink flip chevrons, laser dot). Regenerable byte-for-byte. |
| `app/src/main/res/drawable-nodpi/icon_3d_sdf_0.png` … `icon_3d_sdf_2.png` (1024×1024 grayscale) | same script | SDF depth masks for the three layers. |
| `app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png` (192×192) | same script | Flat composite launcher icon referenced by the Manifest. |
| `store/icon-1024.png` / `store/icon-1024.jpg` (1024×1024) | same script + macOS `sips` JPEG conversion | WP1 store icon placeholder; replaced in WP9 by the full `tools/make_app_icons.py` R1001 pipeline and `make_icon.py --check`. |
| All UI glyphs, the S18 sample deck content/PDF and Roborazzi store frames | later work packages (`SlideIcons.kt`, `SampleDeckContent.kt`, screenshot tests) | Original MIT content; no third-party IP. |

## Copied tooling (MIT, see THIRD_PARTY_NOTICES.md)

- `tools/spatial-lint/` — vendored from the matrix reference apps / PICO kit
  tooling; see `tools/spatial-lint/PROVENANCE.md` and its README.
- `tools/vibelab_check.py` + `vibelab_rules.json` + `test_vibelab_check.py` —
  vendored from the local `vibelab-starter` checker (MIT).
- `scripts/*.sh` — adapted from the matrix sibling repositories.

## Fonts (tooling only, not packaged)

Later store-poster scripts may use Noto Sans SC and Inter from the local asset
library snapshot (SIL Open Font License 1.1). Those fonts are used only on the
authoring machine to render store marketing images; they are not copied into
`app/src/main` and are not part of the APK. The application itself uses the
PICO OS system sans-serif and `FontFamily.Monospace` for timer/page numbers.

## No third-party content

The clean-room rules in the SlideSpace SPEC forbid copying any competitor
application's code, assets, icons, copy or names. The IP gate
(`scripts/check-ip-gate.sh`) enforces the banned vocabulary outside the
`docs/` analysis whitelist.

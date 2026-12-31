# Third-party licenses

Rudy Browser bundles or builds against the components below. Each component
remains under its own license; this file records what ships (or is pinned
for a build that does not ship yet) and the obligations to preserve.

| Component | Pinned version | License | Redistribution notes |
|---|---|---|---|
| Mozilla GeckoView | 159.0.20261102144711 (`engine-gecko/build.gradle`) | Mozilla Public License 2.0 | Covered files must remain available under the MPL-2.0 when modified and redistributed; keep component source notices intact and do not use Mozilla trademarks to endorse derivatives. The AAR SHA-256 is pinned in `gecko-build/gradle/verification-metadata.xml` and `engine-gecko/delivery-feature/build.gradle`. |
| AndroidX libraries (Activity, WebKit, Lifecycle, SavedState) | See `app/build.gradle`, `compose-ui/build.gradle` | Apache License 2.0 | Retain license and notice files when redistributing. |
| Jetpack Compose (UI, Material 3, icons) and Kotlin stdlib | Compose BOM 2025.05.01; Kotlin 2.1.20 (modern root 2.2.10) | Apache License 2.0 | Retain license and notice files when redistributing. |
| Google Play Core Feature Delivery | 2.1.0 (debug-only on-demand prototype) | Apache License 2.0 | Not enabled in the direct-APK builds. |
| JUnit 4 / org.json (tests only) | 4.13.2 / 20180813 | Apache License 2.0 / EPL (test scope) | Test-only; not part of shipped APKs. |
| Tauri 2 / Rust crates (desktop) | See `desktop/src-tauri/Cargo.lock` | MIT / Apache-2.0 per crate | Lockfile is tracked so shipped builds resolve the recorded versions. |
| OS-provided webviews (System WebView, WebView2, WebKitGTK, WKWebView) | platform | platform terms | Provided by the operating system at runtime; not bundled by this project. |

`gecko-build/gradle/verification-metadata.xml` records SHA-256 checksums for
the full resolved dependency graph of the modern build. After changing any
dependency version, regenerate it with
`gecko-build/gradlew -p gecko-build --write-verification-metadata sha256`
(add `--refresh-dependencies` so buildscript classpath artifacts are
recorded too) and commit the result with the version change. Note: `aapt2`
is resolved per platform, so the `-linux`/`-osx` jar entries were added by
hand from Google's Maven repository (local generation runs on Windows and
only records `-windows`); repeat that step for every `aapt2` version bump.

## Not shipped: native Chromium pipeline

`native-chromium/` is a source-only, currently blocked build pipeline (no
Chromium binary is embedded in any APK). Its lock pins Chromium,
Titanium and Vanadium sources in `native-chromium/source-lock.json`.
Titanium/Vanadium components carry GPL-2.0 obligations (corresponding
source and attribution) that would apply before any such build could be
distributed; see `native-chromium/README.md`.

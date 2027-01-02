# Changelog

Semua perubahan penting pada proyek ini dicatat di file ini.
Format mengikuti [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) dan penomoran mengikuti [Semantic Versioning](https://semver.org/).

## [Unreleased]

### Changed
- Native Chromium build tooling: a read-only aggregate host preflight now reports physical-resource uncertainty under WSL; the unreviewed pinned third-party recipe stops before downloads or upstream execution. Existing Android WebView/Gecko APKs and version 0.8.25 remain unchanged.

## [0.8.48] - 2027-01-02

### Added
- MCP & RTunnel configuration in Settings (`app/src/main/java/io/rudycity/tvbrowser/McpConfigPolicy.java`, `app/src/main/java/io/rudycity/tvbrowser/McpSettingsStore.java`, `app/src/test/java/io/rudycity/tvbrowser/McpConfigPolicyTest.java`, `engine-api/src/main/java/io/rudycity/tvbrowser/BrowserChrome.java`, `compose-ui/src/main/java/io/rudycity/tvbrowser/compose/BrowserSettingsDialog.kt`, `app/src/main/java/io/rudycity/tvbrowser/MainActivity.java`): adds an `MCP & TUNNEL` section to `Settings` for managing an optional custom MCP bearer secret key (32–256 printable ASCII chars, generate/save/clear, encrypted via Android Keystore AES-256-GCM in a dedicated `mcp_settings` prefs file on API 23+), toggling background keep-alive (`onPause()`), and toggling opt-in auto-start for the credential-free `trycloudflare.com` quick tunnel when `:rtunnel` is available.

### Changed
- Server & panel settings integration (`app/src/main/java/io/rudycity/tvbrowser/LocalMcpServer.java`, `app/src/main/java/io/rudycity/tvbrowser/LocalMcpPanel.java`, `app/src/main/java/io/rudycity/tvbrowser/LocalMcpProtocol.java`, `app/src/test/java/io/rudycity/tvbrowser/LocalMcpTest.java`, `docs/LOCAL_MCP.md`, `README.md`): `LocalMcpServer` accepts an optional validated custom bearer secret (reusing `McpConfigPolicy.generateHexToken()` when blank), `LocalMcpPanel` applies saved keep-alive and auto-tunnel settings plus provides the `FLAG_SECURE` secret dialog, and `serverInfo.version` advances to `0.8.48`.

Android versionCode 60.

## [0.8.47] - 2027-01-02

### Added
- Opt-in RTunnel Cloudflare quick tunnel integration for `gecko` and `preview` (WebView) flavors (`settings.gradle`, `gecko-build/settings.gradle`, `app/build.gradle`, `app/src/preview/AndroidManifest.xml`, `gecko-build/gradle/verification-metadata.xml`, `app/src/main/java/io/rudycity/tvbrowser/McpTunnelBridge.java`, `app/src/main/java/io/rudycity/tvbrowser/McpTunnelPolicy.java`, `app/src/rtunnel/java/io/rudycity/tvbrowser/McpTunnelBridgeFactory.java`, `app/src/noRtunnel/java/io/rudycity/tvbrowser/McpTunnelBridgeFactory.java`, `app/src/test/java/io/rudycity/tvbrowser/McpTunnelPolicyTest.java`, `.github/workflows/android-apk.yml`, `.github/workflows/android-gecko.yml`): integrates private `github.com/RudyCity/rtunnel` (`0.2.1`, pinned commit `586f1091edf6138b63c05ec5a226531bcd0380dc`) via `-PrudyRtunnelDir` / `RTUNNEL_DIR` or `mavenLocal()` fallback with safe `noRtunnel` bridge on `legacy` (API 19), `onDemandGecko`, and unconfigured CI builds.

### Changed
- MCP server, panel, and keep-alive lifecycle (`app/src/main/java/io/rudycity/tvbrowser/LocalMcpServer.java`, `app/src/main/java/io/rudycity/tvbrowser/LocalMcpProtocol.java`, `app/src/main/java/io/rudycity/tvbrowser/LocalMcpPanel.java`, `app/src/main/java/io/rudycity/tvbrowser/MainActivity.java`, `app/src/test/java/io/rudycity/tvbrowser/LocalMcpTest.java`, `AGENTS.md`, `docs/LOCAL_MCP.md`, `README.md`): allows the exact active `trycloudflare.com` hostname reported by `TunnelService` while keeping constant-time bearer auth and `Origin` rejection; adds Start/Stop Cloudflare tunnel controls and public tunnel URL display in the `FLAG_SECURE` Connection details dialog; keeps the MCP server and tunnel alive across `MainActivity.onPause()` while running and tears down both on explicit Stop or `MainActivity.onDestroy()`; updates `serverInfo.version` to `0.8.47`.

Android versionCode 59.

## [0.8.46] - 2027-01-02

### Changed
- Deduplicated Settings and Browser Tools (`compose-ui/src/main/java/io/rudycity/tvbrowser/compose/BrowserToolsManagerDialog.kt`, `compose-ui/src/main/java/io/rudycity/tvbrowser/compose/BrowserSettingsDialog.kt`): removed duplicate Rendering Engine, Dark Browser Chrome, TV Remote Pointer, and Clear Browsing Data controls from `Browser Tools` (renaming its remaining section to `PAGE MODE & MEMORY` with `Desktop Site Mode` and `Memory & Inactive Tabs`), removed duplicate `Desktop Mode` and `Manage Extensions` (already in the main menu) from `Settings`, and elevated `Settings`' `Clear Browsing Data` row to `dangerContainer`/`onDangerContainer` with `RudyIcons.Trash`. `engine-api` interfaces remain unchanged. Reason: each setting now has a single clear owner instead of appearing in multiple sheets with inconsistent labels.

Android versionCode 58.

## [0.8.45] - 2027-01-02

### Changed
- M3E audit polish (`compose-ui/src/main/java/io/rudycity/tvbrowser/compose/RudyDesignSystem.kt`, `BrowserGestureUi.kt`, `RudyBottomSheet.kt`, `ComposeBrowserHome.kt`, `RudyDesignSystemTest.kt`):
  - Raised the remaining four `44.dp` buttons in `AddEditQuickSiteDialog` and `CustomizeHomeDialog` to `48.dp` (`RudyDimensions.touchTarget`).
  - Replaced all five remaining `tween(...)` calls in `ComposeBrowserHome.kt` with `RudyMotion.defaultEffectsOrSnap` / `defaultSpatialOrSnap`.
  - Added `LocalReducedMotion` reading `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` and subtle `LocalHapticFeedback` detents on search engine chip switches, row swipe reveals, and bottom-sheet dismiss commits.
  - Changed the Home search engine selector row to a centered `FlowRow` so the fifth chip (`Wikipedia`) no longer clips at the right edge on `1080×2400` phones.
  - Verified Light, Dark, `200%` font scale, and `1280×800` tablet layouts on `rudy_shot`.

Android versionCode 57.

## [0.8.44] - 2027-01-02

### Changed
- Search-engine-focused Home redesign (`compose-ui/src/main/java/io/rudycity/tvbrowser/compose/ComposeBrowserHome.kt`, `compose-ui/src/test/java/io/rudycity/tvbrowser/compose/HomeManagementTest.kt`): replaced the duplicate top header/date card and passive search trigger with a quiet top-right Customize button and a centered hero search zone featuring the Rudy mark, live `BasicTextField` search pill with clear/search buttons, and interactive profile-persisted engine selector chips (Google, DuckDuckGo, Bing, Brave, Wikipedia). `HomeStorage.resolveSearchInput` routes bare domains and explicit URLs directly and encodes queries for the selected engine. Reason: makes search the primary Home focal point without removing Favorites, Recent Visits, Bookmarks, or Customize Home controls.

Android versionCode 56.

## [0.8.43] - 2027-01-02

### Changed
- Interactive header swipe-down dismissal for modal bottom sheets (`compose-ui/src/main/java/io/rudycity/tvbrowser/compose/RudyBottomSheet.kt`, `compose-ui/src/main/java/io/rudycity/tvbrowser/compose/BrowserGestureUi.kt`, `compose-ui/src/main/java/io/rudycity/tvbrowser/compose/BrowserExtensionManagerDialog.kt`, `compose-ui/src/main/java/io/rudycity/tvbrowser/compose/ComposeBrowserHome.kt`, `compose-ui/src/test/java/io/rudycity/tvbrowser/compose/RowSwipeRevealPolicyTest.kt`): expanded swipe-down-to-close from the bare drag handle to the entire sheet header (never intercepting body scroll), added live finger-tracking vertical translation with `RudyMotion.defaultSpatial()` rebound and proportional scrim fade, enabled `swipeDismissEnabled = true` on Extensions and Customize Home (keeping `AddEditQuickSiteDialog` draft-protected), and added `SheetDismissPolicy` unit tests. Reason: users expect the sheet to visibly follow a downward header drag and snap back or close cleanly.

Android versionCode 55.

## [0.8.42] - 2027-01-02

### Fixed
- Fast right-swipe interception (`compose-ui/src/main/java/io/rudycity/tvbrowser/compose/BrowserGestureUi.kt`): moved `.pointerInput(...)` before `.graphicsLayer { translationX = offsetPx.value }` so drag coordinates stay in stationary space, and switched the gesture loop to `PointerEventPass.Initial` so fast right-swipes cancel inner `clickable` handlers instead of selecting the tab and dismissing the sheet (caught on `rudy_shot` API 35).
- Home action bar clipping (`compose-ui/src/main/java/io/rudycity/tvbrowser/compose/ComposeBrowserHome.kt`): replaced the horizontally overflowing `widthIn(min = 100.dp)` compact row (which clipped `"History"` to `"Hi"` on 1080×2400 phones) with equal-width stacked icon-above-label segments on compact viewports and tonal `surfaceContainerLow` / `RudyCorners.hero`.

Android versionCode 54.

## [0.8.41] - 2027-01-02

### Changed
- Full Material 3 Expressive design system redesign across `compose-ui` (`RudyDesignSystem.kt`, `RudyBottomSheet.kt`, `BrowserCommonDialogs.kt`, `BrowserGestureUi.kt`, `BrowserTabManagerDialog.kt`, `BrowserBookmarkManagerDialog.kt`, `BrowserHistoryManagerDialog.kt`, `BrowserExtensionManagerDialog.kt`, `BrowserToolsManagerDialog.kt`, `BrowserSettingsDialog.kt`, `ComposeBrowserHome.kt`, `ComposeBrowserToolbar.kt`, `RudyDesignSystemTest.kt`):
  - Added full `surfaceContainerLowest..Highest` tonal hierarchy, `primaryContainer`/`secondaryContainer`/`tertiaryContainer`/`dangerContainer` + `on*Container` and `onDanger` roles, semantic `scrim`, `RudyEmphasizedTypography`, M3E shape tokens (`micro 4dp`, `badge 8dp`, `control 12dp`, `tile 16dp`, `hero 20dp`, `sheet/modal 28dp`, `omnibox CircleShape`, `groupedItem()`), and `RudyMotion` spring tokens (`spatial` vs critically-damped `1.0f` `effects`).
  - Enabled Android 12+ (`API 31+`) Dynamic Color by default with curated Rudy cool-slate fallback on older APIs, keeping semantic `positive`/`danger` stable.
  - Replaced hardcoded private-mode purple hexes (`#A855F7`, `#261933`, `#F3E8FF`) in Tabs with Light/Dark-safe `tertiary`/`tertiaryContainer`/`onTertiaryContainer` roles and fixed Light Mode contrast on destructive dialogs (`onDanger` instead of `foreground`).
  - Raised sub-48dp interactive touch targets to `48dp` across Tab segment/filter/duplicate/close, Bookmark & History row actions, Tools Zoom/Scroll steppers, Settings theme segments, and Menu quick icons.
  - Upgraded `RudyBottomSheet` to `28dp` top corners, `surfaceContainerHigh`, semantic scrim, `imePadding()`, and centered `640dp` max width on tablets.
  - Kept `compose-bom:2025.05.01` unchanged and preserved all `0.8.40` right-slide confirmation gestures and `engine-api` contracts.
  - Predictive back (`app/src/main/java/io/rudycity/tvbrowser/MainActivity.java`): removed the legacy `onBackPressed()` override and registered `installBackCallback()` via `OnBackPressedDispatcher` unconditionally across all flavors (previously gated to `preview`), so legacy/gecko/chromium retain browser Back handling while Android 16+ predictive back is no longer intercepted.

Android versionCode 53.

## [0.8.40] - 2027-01-02

### Changed
- Consistent right-slide item removal across Home and legacy dialogs (`compose-ui/src/main/java/io/rudycity/tvbrowser/compose/ComposeBrowserHome.kt`, `app/src/main/java/io/rudycity/tvbrowser/BrowserDialogGestures.java`, `compose-ui/src/test/java/io/rudycity/tvbrowser/compose/HomeManagementTest.kt`, `app/src/test/java/io/rudycity/tvbrowser/BrowserDialogGesturesTest.java`): Home Recent Visits and Saved Bookmarks rows now render as individual `RudyCorners.tile` cards wrapped in `GestureActionRow`, sliding right to reveal the inline trash confirm button and explicit confirmation dialog before updating the active profile's `history` or `bookmarks` JSON array (preserving unrelated fields and handling escaped `\/` slashes). Legacy Java `BrowserDialogGestures` now requires a right swipe (`dx > 0`) for `Mode.REVEAL` rows and slides the active tab tile or `ListView` row right with damped overdrag before opening the confirmation dialog; `BrowserGesturePolicy` remains untouched. Speed Dial grid tiles keep edit-dialog deletion to avoid colliding in a 4-column grid. Reason: users expect the same right-slide delete confirmation gesture on every removable list item, not only Tabs.

Android versionCode 52.

## [0.8.39] - 2027-01-02

### Changed
- Right-slide item removal (`compose-ui/src/main/java/io/rudycity/tvbrowser/compose/BrowserGestureUi.kt`, `compose-ui/src/main/java/io/rudycity/tvbrowser/compose/BrowserTabManagerDialog.kt`, `compose-ui/src/test/java/io/rudycity/tvbrowser/compose/RowSwipeRevealPolicyTest.kt`): `GestureActionRow` now slides the row card right with spring physics and damped overdrag to reveal an inline danger confirm button (`RudyIcons.Trash` + action label) behind the left edge instead of inserting a red `TextButton` below the card. Applies to Tabs, Bookmarks, and History rows. Swiping left or tapping the displaced card closes the revealed state; tapping the revealed action (or the existing trailing close button) still opens the explicit confirmation dialog before closing or removing an item, with danger-colored confirm button text and `>=48dp` targets. Added `RowSwipeRevealPolicy` unit tests for direction locking, rubber-band drag clamping, and invalid coordinates. Reason: inserting a text action below a swiped card shifted the list layout and did not visually follow the swipe gesture.

Android versionCode 51.

## [0.8.38] - 2027-01-01

### Changed
- Edge swipe handle idle presence (`app/src/main/java/io/rudycity/tvbrowser/BrowserEdgeSwipeView.java`): the back/forward handles no longer stay fully drawn for the whole page, and they no longer draw any background. Only the chevron itself is drawn (transparent fill area, soft shadow for legibility on light or dark pages), blending from muted to accent as the drag approaches commit. After 2.5 seconds idle it fades over 450ms to a smaller, 35%-alpha chevron tucked toward the edge that still marks the rail, and it returns to full presence within 160ms as soon as the rail is touched. Becoming visible again (new history state) restarts the full-presence period. Reason: permanently full-strength pills at both screen edges drew the eye during reading and scrolling, and their filled background covered page content at the edges even though edge navigation is an occasional gesture; the touch rail, threshold, and drag feedback are unchanged.

Android versionCode 50.

## [0.8.37] - 2026-12-31

### Added
- Home pull-to-refresh (`compose-ui/src/main/java/io/rudycity/tvbrowser/compose/ComposeBrowserHome.kt`, `compose-ui/src/main/res/values/strings_chrome.xml`, `compose-ui/src/main/res/values-in/strings_chrome.xml`): dragging down while the modern Home is at its top position now reveals a circular accent loading indicator at the top center. The arc fills with pull progress (72dp trigger, damped resistance, push-back cancels), and releasing past the trigger holds the indicator at its resting position with an indeterminate spin while the existing `refreshSignal` path reloads speed dial sites, recent history, saved bookmarks, home preferences, and wallpaper from preferences. Reason: the app-owned Home was scrollable but gave no refresh affordance or loading feedback at the top; webpages are intentionally unchanged because renderer touch interception would break page scrolling and the browser-owned gesture model.

Android versionCode 49.

## [0.8.36] - 2026-12-31

### Changed
- Edge swipe handles (`app/src/main/java/io/rudycity/tvbrowser/BrowserEdgeSwipeView.java`): the left/right edge rails for previous/next page now draw a slate pill tab with a chevron (back on the left rail, forward on the right rail) instead of a plain vertical line. The pill grows and fills with the accent color as the drag approaches the 64dp commit threshold, peeks flush to the page edge at commit, and settles back on release or cancel. Reason: a bare 3dp line did not read as a swipe target or show how far the gesture still had to travel; the rail stays browser-owned (never an overlay on the renderer) and the gesture policy, thresholds, system-gutter handling, and accessibility equivalents are unchanged.

Android versionCode 48.

## [0.8.35] - 2026-12-31

### Fixed
- Desktop CI clippy on Linux/macOS (`desktop/src-tauri/src/main.rs`, `desktop/src-tauri/src/adblock.rs`): the Windows-only helpers `native_counter`, `host_of`, `normalize_host`, `host_matches`, `is_blocked_host` and `should_block_request` are now gated with `#[cfg(any(windows, test))]`. Reason: with `-D warnings` the desktop workflow failed on Linux/macOS because these functions are only called from the Windows WebView2 hook (and from tests), so the compiler reported them dead outside Windows; the failure predates this change (desktop workflow red since 2026-12-29).

Desktop version 0.1.11. Android versionCode 47.

## [0.8.34] - 2026-12-31

### Fixed
- Dependency verification on Linux (`gecko-build/gradle/verification-metadata.xml`): added hand-recorded SHA-256 entries for the `aapt2` `-linux` and `-osx` jars from Google's Maven repository. Reason: the metadata was generated on Windows, which only records the `-windows` aapt2 classifier, so Linux CI failed verification in `compileGeckoDebugNavigationResources`. `THIRD_PARTY_LICENSES.md` now documents this step for future `aapt2` bumps.

Android versionCode 46.

## [0.8.33] - 2026-12-31

### Fixed
- Local MCP server shutdown (`app/src/main/java/io/rudycity/tvbrowser/LocalMcpServer.java`, `app/src/test/.../LocalMcpTest.java`, `app/src/androidTestGecko/.../LocalMcpAndroidTest.java`): `stop()` now joins the serve thread (bounded) after closing the listener and peer socket, so a returned stop means the loop has exited; the stopped-server assertions in both socket-test copies allow a short bounded settle before requiring connection refusal. Reason: on Linux CI the Android APK workflow failed deterministically at the post-stop assertion because a connect could still complete against the dying backlog after `listener.close()` returned, even though the same test passed on Windows.

Android versionCode 45.

## [0.8.32] - 2026-12-31

### Changed
- Engine ownership (`app/src/main/java/io/rudycity/tvbrowser/EngineFactory.java`, `MainActivity.java`): when the user explicitly selected GeckoView or Embedded Chromium and that renderer fails to start, tab creation now fails closed with a message to choose another engine instead of silently continuing in System WebView; the `auto` preference keeps its documented fallback. A crashed normal renderer now asks before reopening the page in System WebView, explaining that cookies and history are separate. Reason: a fallback renderer has a different cookie jar and permission model than the engine the user chose, so crossing that boundary needs an explicit user decision, matching the existing private-tab policy.
- Legacy cleartext (`app/build.gradle`, `BrowserNetworkPolicy.java`, `MainActivity.java`): the default `cleartextPolicy` is now `false` with the legacy flavor opting in explicitly; downloads over HTTP are blocked in every build including legacy, and plain-HTTP navigations in the legacy build show a warning toast. Reason: the inherited `true` default meant any future flavor silently allowed cleartext, and a downloaded file opened later carried substitution risk long after the page visit.

### Fixed
- GeckoView artifact integrity (`gecko-build/gradle/verification-metadata.xml`): the shipping Gecko build now verifies the GeckoView 159.0.20261102144711 AAR against its pinned SHA-256 (`8b8c3b67...95aea`, the same digest the delivery-feature extractor enforced) during dependency resolution. Reason: the regular APK path previously trusted the Maven repository over TLS plus the version string only.
- License notices (`NOTICE`, `THIRD_PARTY_LICENSES.md`, `docs/NETWORK_SECURITY.md`): added a root NOTICE and a third-party license inventory covering GeckoView (MPL-2.0), AndroidX/Compose/Kotlin (Apache-2.0) and the not-yet-shipped native Chromium pipeline (GPL-2.0 obligations for Titanium/Vanadium). Reason: builds redistributing MPL/GPL components carried no license record in the repository. No project LICENSE is granted by this change; adopting one remains an owner decision.

Android versionCode 44.

## [0.8.31] - 2026-12-31

### Changed
- CI supply chain (all nine workflows in `.github/workflows/`): every action is now pinned to a full commit SHA with the original version kept as a comment, checkout no longer persists credentials into the workspace, and the desktop build job runs with `contents: read` on every trigger including pull requests (only the publish job retains `contents: write`). Reason: a retagged action release or a pull-request build could otherwise reach the write/release tokens and the signing secrets. The Gecko CI signature checks now use the build-tools version the workflow actually installs (36.0.0), and a committed Gradle wrapper pins the build tool locally.
- Release preview publisher (`.github/workflows/release-preview.yml`): the release tag, title and notes now derive the version from `scripts/android-version.py` at the tested source commit instead of the stale hardcoded 0.8.0 identity, and every APK must pass `apksigner verify` before publication. Reason: publishing current sources previously mislabeled the release, and signature validity was only implied by upstream jobs.
- Android release builds (`app/build.gradle`): packaging a release variant without the four `RUDY_ANDROID_*` signing variables now fails closed instead of silently producing an unsigned APK. Reason: an unsigned artifact is indistinguishable from a signed one in a file listing.

### Fixed
- Desktop adblock toggle (`desktop/src-tauri/build.rs`, `desktop/src-tauri/capabilities/desktop-shell.json`): registered `browser_adblock_set` in the ACL app manifest and granted `allow-browser-adblock-set` to the trusted shell. Reason: the command existed but Tauri denied it, so disabling ad-blocking in Settings had no effect and blocking could never be turned off.
- Desktop downloads (`desktop/src-tauri/src/downloads.rs`): redirects now refuse HTTPS-to-HTTP downgrades and non-public targets (loopback, private, link-local and local names), streaming fails after a 60-second stall or past a 4 GiB cap, and completed files are tagged as internet-originated (Windows Zone.Identifier / macOS quarantine) where the OS supports it. Reason: the previous fetcher followed redirects anywhere including LAN services, could hang or fill the disk forever, and opened downloaded executables without platform download warnings.
- Desktop dependencies (`desktop/.gitignore`, `desktop/src-tauri/Cargo.lock`): `Cargo.lock` is now tracked so release builds resolve the reviewed crate versions. Reason: floating resolution let every installer build silently pick up the newest compatible crates.

Desktop version 0.1.10. Android versionCode 43.

## [0.8.30] - 2026-12-31

### Added
- Local MCP: manually prepare up to 500 characters of public excerpt from an eligible normal example-domain page, review exact text, approve once, or cancel. No DOM access; stale page generation and owner changes reject approval. Explicitly labelled untrusted content is consumed once and revocable.
- Local MCP: accept one pending navigation proposal to an exact HTTPS IANA example-domain root. Browser user reviews exact destination and either declines or taps Open & stop; the session is revoked before normal browser navigation. No unreviewed URL paths, credentials, ports, private/local hosts, query/fragment, remote mutation or automated browsing.
- 98/98 host and 6/6 Android tests pass, including actual production-panel acceptance with a synthetic example origin and recording navigation callback: preview/approval, stale page denial, decline, and stop-before-open. Negative authentication closes cleanly after bounded body discard. Offline, physical and ChatGPT integration boundaries remain explicit.

## [0.8.29] - 2026-12-31

### Added
- Local MCP prototype: an opt-in foreground panel exposes authenticated read-only browser health and a one-use, explicitly approved HTTPS example-domain origin. Loopback-only transport uses JSON-RPC/MCP 2025-06-18; no web-page extraction, remote listener, navigation automation, cookies, history, private tabs, or model keys. Closing the panel, pausing the activity or stopping the session revokes access; switching or navigating clears the share.
- Added real local socket tests for initialization, tool schemas, single-use consent, stop, bearer rejection and Host/Origin guards. 96/96 host tests and 3/3 Android 15 x86_64 instrumentation tests passed on local sockets. Actual UI start/stop, Home share denial and pause-to-Home revocation passed. Live positive share and physical Oppo acceptance are not tested. Existing 0.8.28 extension behavior is unchanged.

## [0.8.28] - 2026-12-30

### Fixed
- GeckoEngine.java reports selected, paused, and destroyed sessions to the official WebExtensionController.setTabActive API in addition to renderer activation. The pinned GeckoView 159 tracks extension active tabs through GeckoView:WebExtension:SetTabActive, not GeckoView:SetActive. This restores genuine extension action callbacks without changing signature checks, permissions, private browsing restrictions, or origin guards.
- QA: the previous focus-only experiment (runtime-only action, session-merged action, and runtime-default action on the same tab) reached Android/Gecko focus and dispatched but timed out three times; the speculative change was removed. On 0.8.28 the actual permission-free static popup rendered its marker, signed Mozilla AMO TabQR 1.6 rendered a QR independently decoded as https://example.com/, dismiss/disable/absence/uninstall passed, new Home tab refused an action, and switching back to the original HTTPS tab restored popup rendering. Android 15 x86_64 and 93/93 unit tests; physical Oppo not run.

## [0.8.27] - 2026-12-30 (development candidate, NO-GO)

### Added
- Run enabled Firefox WebExtension actions explicitly on the active HTTPS tab. Gecko owns action dispatch and extension popup rendering; popup sessions are restricted to the same extension origin and closed on navigation, tab change, or dismissal. QA: real AMO TabQR installed and action picker offered it on HTTPS; explicit action click did not render the popup. Debug-only event counters added for callback/guard diagnosis. Repeated exact cc68b61 test confirmed CLICK_DISPATCH followed by CALLBACK_TIMEOUT, no toggle callback or guard rejection. The failure occurs before popup creation; no tester distributed. Added a separate debug-assets-only static popup fixture and enum-only action provenance. Controlled Android 15 test: local permission-free fixture install and actual HTTPS page passed; ACTION_UPDATE_RUNTIME x2, ACTION_UPDATE_SESSION x1, PICK_SESSION_MERGED, CLICK_DISPATCH, CALLBACK_TIMEOUT, no toggle callback or popup paint. The static fixture reproduces the TabQR failure before popup construction. No user APK.

## [0.8.26] - 2026-12-30

### Changed
- Hide unavailable standalone Chromium in the shared engine chooser and remove the unverified companion launch and unsupported Chrome compatibility action. System WebView, real Firefox and its optional delivery action are unchanged. Existing stored requests still use the original strict renderer capability/fallback policy.

## [0.8.25] - 2026-12-30

### Fixed
- PDF menu reports the active renderer's true eligibility, including Home, Firefox HTTPS requirement, pending export, and missing Android printing. WebView print launch failure returns safely instead of closing the browser. Both menu paths recheck eligibility on action.

## [0.8.24] - 2026-12-30

### Changed
- QA evidence: exact final-guard debug bundle confirmed base startup/cancel, local simulation restart, and separately actual PackageManager partial feature mount and explicit Firefox startup. Temporary QA path logging was removed after comparison. Actual Play delivery and clipboard acceptance remain NO-GO.
- Debug-only native-only Gecko delivery prototype retains unmodified provider/Java and omni in base, with checksum-locked 39 native libraries confined to the optional feature. Actual base-only startup and consent cancellation passed. Local feature delivery extracted valid binaries but explicit Firefox launch failed in Android linker namespace; exact preinstalled signed splits started Firefox. Renderer is now gated on Android-mounted split rather than extracted simulation files. Distribution remains NO-GO pending full actual delivery and clipboard acceptance.

## [0.8.23] - 2026-12-30

### Added
- Debug-only optional Gecko bundle prototype under the modern Gradle root, with separate test package, explicit official Feature Delivery request and authentic architecture splits. The ordinary APK flavors remain unchanged.
- Bundle layout QA gate validates that Gecko native libraries and resources are isolated in the optional feature. An additional base manifest gate rejects the known eager Gecko provider crash; local base-only API35 emulator launch failed, so this prototype remains NO-GO and is not a downloadable tester.

## [0.8.22] - 2026-12-30

### Changed
- Native Chromium source-only build now checks Linux x86-64, known memory and build-parent availability before creating a checkout. APK validation requires the signing verifier, the expected Chromium ARM64 shared library, and actual TV launcher intent metadata. These are structural checks, not proof of a functioning browser or extension runtime.
- Document the genuine on-demand engine distribution path and the separate APK option. Existing app identities, login data and packaged Gecko/WebView behavior are unchanged. No Chrome extension runtime is shipped.

## [0.8.21] - 2026-12-30

### Fixed
- Firefox GeckoView exposes its actual WebExtensions manager on both Compose and native browser menus, instead of showing the built-in WebView-only tools. Explicit source/permission, installation and uninstall confirmations remain in place.
- Runtime-wide Firefox extension prompt ownership follows the active normal Gecko tab; switching or dismissing pending prompts fails closed. Private tabs and stale dialogs cannot alter the installed add-on store. Direct HTTPS .xpi input rejects credentials and fragments before requesting a source review.

### Changed
- Android 0.8.21 / versionCode 33; package identities and signing unchanged.

## [0.8.20] - 2026-12-30

### Fixed
- Gecko's app-owned direct `about:blank` Home reset now succeeds silently. External and popup navigation remain HTTPS-only, and insecure/unsupported navigation continues to report errors.

### Changed
- Android 0.8.20 / versionCode 32. Existing app IDs and signing configuration unchanged; separate Gecko build provides real GeckoView and System WebView.

## [0.8.19] - 2026-12-30

### Added
- Browser profile registry and management dialog, exposed in phone/tablet Tools and native TV menu. Create, rename, change avatar color, switch and explicitly delete inactive profiles. Profile-specific preferences, bookmark/history and tab-address restoration remain separate from the original browser.
- Modern WebView profile binding through AndroidX WebKit 1.12.1, checked for actual provider support before creating a named renderer; default profile keys and sessions remain unchanged. Separate profiles never fall back to shared storage.
- Scoped popup binding, profile cookie access and storage handling, ID/EN labels, and profile identity unit tests. Loaded provider profiles may require a process restart before deletion.

### Fixed
- Engine chooser reports actual renderer and marks unavailable packaged engines. Explicit switches initialize the requested renderer before closing old tabs or persisting the request; failure preserves existing tabs. Selecting the already-active renderer retains its live tabs.

### Changed
- Android 0.8.19 / versionCode 31; application IDs and signing configuration unchanged. Single activity routing prevents concurrent browser instances from racing profile selection. Global browser storage clear is disabled when any extra profile exists.

## [0.8.18] - 2026-12-29

### Fixed
- Prevent the horizontal gesture rail container from measuring the weighted browser content with unbounded height during baseline alignment. Compose's scrollable start screen now receives the actual bounded viewport. Gesture routes and fullscreen remain unchanged.

## [0.8.17] - 2026-12-29

### Added
- Browser-owned inward edge swipe rails navigate Back/Forward without intercepting webpage touch. System gesture gutters remain reserved.
- Header-only swipe-down on ordinary browser sheets; item swipe reveals Close/Remove and requires explicit confirmation. Existing controls remain accessible. Bookmark drafts require discard confirmation.

## [0.8.16] - 2026-12-29

### Changed
- Original flat launcher mark, adaptive/round and legacy icons, and matching TV banner.

### Fixed
- Renderer-requested video fullscreen takes the whole available display, hides browser chrome and system bars, and restores the browser on exit. WebView custom-view and Gecko fullscreen lifecycle are kept distinct; device verification is pending.

## [0.8.15] - 2026-12-29

### Changed
- Native browser controls: responsive one/two-row TV layout, line icons, clear remote focus, bounded narrow-width actions, localized shell and start page.
- Compose browser toolbar: space for the address field, 48dp accessible action targets, separate tab select/close targets and a calmer customizable home surface.
- Android version 0.8.15 / versionCode 27. Package identity, signing policy, engine and browser workflows remain unchanged; build and device interaction verification are pending.

### Fixed
- Capture the typed address before clearing Compose focus so the previous hostname cannot replace the pending navigation value.

## [0.8.14] - 2026-12-29

### Fixed
- `MainActivity.java` dan `BrowserWindowCallback.java`: rute perintah remote/keyboard melalui API Window.Callback standar tanpa override AndroidX yang dibatasi; semua input lain tetap diproses callback asli.
- `BrowserWindowCallbackTest.java`: uji konsumsi tombol, fallback satu kali dan penerusan seluruh callback platform.

### Changed
- `app/build.gradle` dan `README.md`: versi Android 0.8.14, versionCode 26; identitas paket, SDK, ABI dan kebijakan penandatanganan tetap. Pengujian fisik masih diperlukan.

## [0.8.13] - 2026-12-29

### Fixed
- `app/src/main/AndroidManifest.xml`: gunakan nama izin standar Android `android.permission.ACCESS_NETWORK_STATE` agar deklarasi status jaringan dikenali. Perbaikan ini bukan bukti bahwa kegagalan instalasi pada perangkat fisik telah teratasi.

### Changed
- `app/build.gradle` dan `README.md`: versi Android 0.8.13, versionCode 25; identitas paket, kebijakan ABI, min/target SDK dan penandatanganan tetap. Build dan verifikasi instalasi masih menunggu QA.

## [0.8.12] - 2026-12-28

### Changed
- `app/build.gradle`: Preview memakai target SDK 35 dengan min SDK 21; Legacy tetap target 28 dan Gecko tetap target 36. Versi Android 0.8.12, versionCode 24.
- `app/src/preview/AndroidManifest.xml` dan `app/src/main/java/io/rudycity/tvbrowser/MainActivity.java`: gunakan AndroidX back dispatch untuk Preview dan deklarasikan visibilitas hanya untuk paket companion Chromium opsional.
- `.github/workflows/android-apk.yml`: pastikan target SDK Legacy dan Preview sesuai kontrak APK, selain pemeriksaan versi dan tanda tangan.
- `README.md`: jelaskan batas dukungan dan instalasi Preview tanpa menonaktifkan Play Protect.

### Fixed
- `app/src/main/java/io/rudycity/tvbrowser/MainActivity.java`: pada Android 15, lindungi kontrol Preview dari system bars, cutout dan keyboard tanpa mengubah desain atau target varian Legacy.
- `app/src/androidTestPreview/java/io/rudycity/tvbrowser/ModernPreviewCompatibilitySmokeTest.java`: uji target SDK Preview dan penerapan inset Android 15 pada root aktual.

## [0.8.11] - 2026-12-28

### Fixed
- `app/src/main/java/io/rudycity/tvbrowser/MainActivity.java` dan `TabRestorePolicy.java`: simpan tujuan navigasi dan tab Home dengan aturan sama pada penyimpanan sesi dan instance state. Pemulihan memakai tab awal yang sudah tersedia, sehingga kegagalan membuka tab tambahan tidak menutup tab awal.

### Changed
- `app/src/test/java/io/rudycity/tvbrowser/TabRestorePolicyTest.java`: uji penyimpanan Home, tujuan navigasi, pilihan tab, dan batas pilihan setelah pemulihan.
- `app/build.gradle`: versi Android 0.8.11, versionCode 23.
- `.github/workflows/android-apk.yml`, `android-gecko.yml`, `signed-gecko-candidate.yml`, `scripts/android-version.py` dan `scripts/tests/test_android_version.py`: validasi versi APK dari konfigurasi checkout, sehingga pemeriksaan tetap ketat saat versi Android berubah.
- `README.md`: jelaskan pemulihan sesi dan kemampuan tab yang sudah tersedia.

## Local desktop and tab history (retained during consolidation)

## [0.8.13] - 2026-11-30

### Added
- `desktop/src-tauri/src/adblock.rs`: satu daftar host iklan/pelacak bawaan berisi 83 sufiks, pencocokan pada batas label, pengecualian same-site dan main-frame, serta generator script document-start. Browser desktop sebelumnya tidak punya pemblokir iklan sama sekali; pengguna harus memasang proxied blocker sendiri untuk hasil serupa.
- `desktop/src-tauri/src/adblock_windows.rs`: lapisan jaringan asli untuk Windows lewat COM WebView2. Hook `on_web_resource_request` milik Tauri tidak pernah dipanggil `tauri-runtime-wry` untuk HTTP(S) di stack ini, sehingga filter dipasang langsung ke `ICoreWebView2` untuk semua resource context kecuali `DOCUMENT`. Permintaan yang cocok dijawab 403 sebelum keluar dari renderer.
- `desktop/src/browser-data.js`, `desktop/index.html`, `desktop/src/main.js`, `desktop/src/strings.js`: setelan `adBlock` yang aktif secara default, kartu "Ad blocking" di Settings dengan sakelar dan jumlah permintaan yang diblokir per halaman, dalam bahasa Inggris dan Indonesia.
- `app/src/main/java/io/rudycity/tvbrowser/ExtensionScripts.java`: `TRACKER_COSMETIC`, script document-end yang menyembunyikan kontainer iklan umum. Sebelumnya pemblokir Android hanya menolak request dan tidak menyentuh markup iklan yang sudah terlanjur di-parse.
- `desktop/src-tauri/src/main.rs` dan `app/src/main/java/io/rudycity/tvbrowser/ExtensionPolicy.java`: test untuk pencocokan host, pengecualian main-frame dan same-site, jumlah entri filter, isi script cosmetic, serta pencacah permintaan per tab.

### Changed
- `app/src/main/java/io/rudycity/tvbrowser/ExtensionPolicy.java`: daftar host naik dari 9 entri menjadi 83 entri yang sama dengan daftar desktop, mencakup jaringan iklan besar, exchange, pengukuran, dan SDK mobile. Alasannya: daftar lama hanya menutup Google, AppNexus, The Trade Desk, Scorecard Research dan Hotjar sehingga sebagian besar iklan lolos.
- `app/src/main/java/io/rudycity/tvbrowser/WebViewEngine.java`: `injectPageExtensions` menyuntikkan script cosmetic iklan pada setiap halaman selesai dimuat bila add-on ad blocker aktif untuk URL tersebut.
- `app/src/main/java/io/rudycity/tvbrowser/ExtensionUi.java`: dialog status proteksi kini menampilkan jumlah host filter dan menyebut lapisan cosmetic, bukan lagi menyebut "daftar kecil".
- `desktop/README.md`, `README.md`: klaim "ad and tracker filtering is not implemented" diganti dengan batasan yang sebenarnya. Kedua lapisan berjalan, tetapi keduanya bukan proxy maupun mesin filter-list, dan iklan dari host di luar daftar tetap termuat.
- `desktop/src-tauri/Cargo.toml`: menambah dependensi `webview2-com` dan `windows` khusus target Windows dengan versi yang sama seperti yang sudah ada di `Cargo.lock`.

### Notes
- Verifikasi: `cargo test` (70 test, 0 gagal), `cargo clippy --all-targets -- -D warnings` (bersih), `cargo fmt --check` (bersih), `bun test` (68 test, 0 gagal), `bun run build` (sukses), `:app:testLegacyDebugUnitTest`, `:app:testPreviewDebugUnitTest` dan `:compose-ui:testDebugUnitTest` (BUILD SUCCESSFUL).
- Versi 0.8.13 (`versionCode` 25) di `app/build.gradle` dan desktop 0.1.9 di `desktop/package.json`, `desktop/src-tauri/tauri.conf.json`, serta `desktop/src-tauri/Cargo.toml` sudah dinaikkan pada commit ini.
- Daftar host Android dan desktop tidak bisa berbagi satu sumber karena satu modul JVM dan satu modul Rust; kedua berkas saling merujuk di komentar dan harus diubah bersama.

## [0.8.12] - 2026-11-30

### Changed
- `desktop/src-tauri/src/main.rs`: pemilihan tab setelah close kini memakai tab yang aktif sebelumnya untuk semua tab, bukan hanya tab baru. `TabCollection` menyimpan `previous_active`, `activate()` mencatat tab yang digantikan, dan `close()` kembali ke tab itu sebelum jatuh ke tetangga strip. Field `TabInfo.opener` dihapus karena aturan pemilihan tab tidak lagi disimpan per tab.
- `desktop/src-tauri/src/main.rs`: pengalihan popup ke tab peminta juga memakai `activate()`, sehingga tab yang digantikan ikut tercatat.
- `app/src/main/java/io/rudycity/tvbrowser/MainActivity.java`: `previousActiveTab` dicatat saat tab dibuat atau dipindah dan dikosongkan saat semua sesi tab dibersihkan; `closeBrowserTab` memakai aturan yang sama seperti desktop.
- `app/src/main/java/io/rudycity/tvbrowser/TabClosePolicy.java`: parameter `openerIndex` menjadi `previousActiveIndex` dan dokumentasi aturan diperbarui.
- `desktop/README.md`: menjelaskan bahwa Rust menentukan tab aktif setelah close lewat payload `browser_tab_close`, sehingga UI lokal tidak boleh menghitung tetangga sendiri.

### Added
- `app/src/androidTestPreview/java/io/rudycity/tvbrowser/WebViewTabSessionSmokeTest.java`: skenario `closingANewTabReturnsToThePreviousActiveTab` untuk WebView, memakai tiga tab dan memeriksa renderer serta visibilitas tab asal.
- `app/src/androidTestGecko/java/io/rudycity/tvbrowser/GeckoTabSessionSmokeTest.java`: skenario yang sama untuk GeckoView.
- `desktop/src-tauri/src/main.rs`: test `closing_a_new_tab_returns_to_the_tab_used_before_it`, `closing_a_tab_falls_back_when_the_tab_used_before_it_is_gone`, dan `activating_a_tab_remembers_the_tab_that_was_active`.
- `app/src/test/java/io/rudycity/tvbrowser/TabClosePolicyTest.java`: test disesuaikan ke semantik tab-aktif-sebelumnya, termasuk fallback dan daftar tab kosong.

### Changed (versi dan dokumentasi)
- `app/build.gradle`: `versionName` 0.8.11 menjadi 0.8.12 dan `versionCode` 23 menjadi 24.
- `desktop/package.json`, `desktop/src-tauri/tauri.conf.json`, `desktop/src-tauri/Cargo.toml`: versi 0.1.7 menjadi 0.1.8.
- `README.md`: nomor versi Development disegarkan ke 0.8.12.

### Notes
- Verifikasi: `cargo test` di `desktop/src-tauri` lulus (57 test, 0 gagal pada tree commit ini), `testLegacyDebugUnitTest`, `testPreviewDebugUnitTest`, dan `testGeckoDebugUnitTest` sama-sama BUILD SUCCESSFUL dengan `TabClosePolicyTest` 4/4 di tiga flavour, serta `compilePreviewDebugAndroidTestJavaWithJavac` dan `compileGeckoDebugAndroidTestJavaWithJavac` berhasil.
- Flavour gecko memakai project terpisah `gecko-build` dan Gradle 9.3.1 karena AGP 9.1.1 menolak Gradle 8.14.3 yang dipakai project root.
- Smoke test emulator baru diverifikasi sampai kompilasi; eksekusi `connected*AndroidTest` tetap berjalan di CI emulator karena sesi ini tidak memiliki device.

## [0.8.11] - 2026-11-30

### Fixed
- `desktop/src-tauri/src/main.rs`: setiap tab kini mencatat tab asal (`opener`) saat dibuat, dan `TabCollection::close` memilih tab asal itu ketika tab aktif ditutup. Sebelumnya pilihan selalu jatuh ke tab yang menggeser posisi di strip, sehingga menutup tab baru melompat ke tab terakhir, bukan tab yang aktif sebelumnya. `reveal_tab()` dipakai bersama oleh aktivasi dan penutupan tab agar webview tab yang menjadi aktif ditampilkan lagi setelah tab di atasnya ditutup.
- `desktop/src/main.js`: `closeTab()` mengikuti `activeId` dari payload `browser_tab_close` dan tidak lagi memanggil `browser_tab_activate` untuk tetangga hasil hitungan frontend, sehingga hanya backend yang menentukan tab tujuan.
- `desktop/src/tab-model.js`: `neighbourIdOnClose()` dihapus karena aturan pemilihan tab setelah close kini hanya dimiliki backend.
- `app/src/main/java/io/rudycity/tvbrowser/MainActivity.java`: `BrowserTab.opener` menyimpan tab asal, dan `closeBrowserTab` memakai `TabClosePolicy` sehingga menutup tab baru kembali ke tab asal, bukan ke tab terakhir di daftar.

### Added
- `app/src/main/java/io/rudycity/tvbrowser/TabClosePolicy.java`: helper murni untuk memilih indeks tab tujuan setelah close (opener, fallback tetangga, atau -1 bila tidak ada tab tersisa).
- `app/src/test/java/io/rudycity/tvbrowser/TabClosePolicyTest.java`: unit test untuk tab asal, fallback tetangga, tab terakhir, dan daftar kosong.
- `desktop/src-tauri/src/main.rs`: test `closing_a_new_tab_returns_to_the_tab_that_opened_it` dan `closing_a_new_tab_falls_back_when_its_opener_is_gone`.

### Changed
- `desktop/test/tab-model.test.js`: test `neighbourIdOnClose` dihapus bersama helper-nya; test helper yang tersisa tetap berjalan.
- `app/build.gradle`: `versionName` 0.8.10 menjadi 0.8.11 dan `versionCode` 22 menjadi 23.
- `desktop/package.json`, `desktop/src-tauri/tauri.conf.json`, `desktop/src-tauri/Cargo.toml`: versi 0.1.6 menjadi 0.1.7.
- `README.md`: nomor versi Development disegarkan ke 0.8.11.

### Notes
- Perbaikan menyentuh dua platform karena aturan close tab terduplikasi di backend desktop dan `MainActivity`. Verifikasi otomatis memakai `cargo test` (56 test), `bun test` (65 test), dan unit test JVM Android; klik manual di GUI belum bisa dilakukan dari sesi agen.

## [0.8.10] - 2026-11-28

### Fixed
- `desktop/src-tauri/src/main.rs`: menambahkan `#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]` sehingga binary release Windows memakai subsystem GUI, bukan console, dan tidak memunculkan jendela terminal saat dijalankan.
- `desktop/src-tauri/src/main.rs`: menyetel `auto_resize()` dan memperbarui ukuran webview `main-ui` di `layout_content_views()` saat jendela di-maximize atau diubah ukurannya, serta menyamakan warna latar jendela dengan tema gelap aplikasi.
- `desktop/src-tauri/src/main.rs`: menangani `WindowEvent::CloseRequested` dengan `api.prevent_close()`, `window.hide()`, dan `std::process::exit(0)` agar tombol close jendela menutup aplikasi dan prosesnya secara pasti pada Windows multi-webview.
- `desktop/src/main.js`: `createTab` kini memakai payload `{ tabs, activeId }` dari `browser_tab_new` melalui `applyTabs()` dan `syncActiveTab()`, bukan memanggil `browser_tab_activate` dengan `undefined`.
- `desktop/src-tauri/src/main.rs`: menandai command Tauri yang memanggil API window/webview (termasuk `browser_tab_new`, `browser_tab_close`, `browser_navigate`, `browser_layout`, dan navigasi) dengan `#[tauri::command(async)]` agar dieksekusi di luar callback `WebResourceRequested` main thread Windows, sehingga pembuatan tab WebView2 (`Window::add_child`) dan IPC `http://ipc.localhost` tidak deadlock/menggantung saat startup maupun navigasi.
- `desktop/src/navigation.js`, `desktop/src/main.js`: menambahkan `classifyNavigationError` dan `runAttempt` agar kegagalan navigasi non-skema menampilkan alasan error backend/IPC sebenarnya alih-alih selalu menampilkan `error.addressRejected`.

### Changed
- `desktop/test/navigation.test.js`: menambahkan unit test untuk `classifyNavigationError`.
- `desktop/package.json`, `desktop/src-tauri/tauri.conf.json`, `desktop/src-tauri/Cargo.toml`: versi 0.1.5 menjadi 0.1.6.
- `app/build.gradle`: `versionName` 0.8.9 menjadi 0.8.10 dan `versionCode` 21 menjadi 22.
- `README.md`: nomor versi Development disegarkan ke 0.8.10.
- `desktop/README.md`: mendokumentasikan penyebab `Low Mandatory Level` pada direktori build yang memicu kegagalan ekstraksi NSIS ke `%TEMP%` serta exit code `0xC0000142` pada binary portable.

## [0.8.9] - 2026-11-28

### Changed
- `desktop/src-tauri/tauri.conf.json`: installer Windows memakai `installMode: currentUser`, sehingga instalasi berjalan per pengguna tanpa permintaan elevasi UAC.
- `desktop/package.json`, `desktop/src-tauri/tauri.conf.json`, `desktop/src-tauri/Cargo.toml`: versi 0.1.4 menjadi 0.1.5.
- `app/build.gradle`: `versionName` 0.8.8 menjadi 0.8.9 dan `versionCode` 20 menjadi 21.
- `README.md`: nomor versi Development disegarkan ke 0.8.9.
- `desktop/README.md`: catatan instalasi per pengguna, penyebab pesan "Error writing temporary file" pada NSIS, dan jalur cadangan berupa exe portable.

### Notes
- Laporan pengguna tentang "Error writing temporary file" saat menjalankan installer diselidiki: installer tidak memiliki tanda file dari internet, Smart App Control mati, tidak ada aturan ASR, Controlled Folder Access mati, dan `%TEMP%` pengguna bisa ditulis. Versi terpasang tetap 0.1.0 setelah percobaan, jadi instalasi memang tidak selesai.
- Percobaan menjalankan installer dari sesi agen tidak menghasilkan bukti karena pembuatan proses GUI di sesi ini menggantung, sehingga perbaikan mode `currentUser` belum terverifikasi lewat instalasi nyata. Exe portable disediakan sebagai jalur yang tidak bergantung pada NSIS.

## [0.8.8] - 2026-11-28

### Added
- `desktop/src/browser-data.js`: riwayat unduhan kini menyimpan status, byte diterima, ukuran total, dan alasan gagal, dengan `upsertDownload` untuk pembaruan dan `markInterruptedDownloads` untuk pemulihan saat aplikasi dibuka kembali.
- `desktop/`: status `interrupted` untuk unduhan yang belum selesai saat aplikasi ditutup, lengkap dengan label Inggris dan Indonesia serta warna status tersendiri.

### Changed
- `desktop/src/main.js`: progres unduhan disimpan paling sering setiap 1,5 detik, sedangkan status terminal disimpan langsung; unduhan dari tab privat tetap tidak dicatat.
- `desktop/package.json`, `desktop/src-tauri/tauri.conf.json`, `desktop/src-tauri/Cargo.toml`: versi 0.1.3 menjadi 0.1.4.
- `app/build.gradle`: `versionName` 0.8.7 menjadi 0.8.8 dan `versionCode` 19 menjadi 20.
- `README.md`: nomor versi Development disegarkan ke 0.8.8.
- `desktop/README.md`: dokumentasi riwayat unduhan persisten, batas resume setelah restart, dan catatan bahwa paket MSI memerlukan Windows Installer service.

### Fixed
- Daftar unduhan tidak lagi kosong setelah aplikasi ditutup dan dibuka kembali; unduhan yang terhenti muncul sebagai `interrupted`, bukan hilang.

### Notes
- Build lokal 0.1.3 menghasilkan installer NSIS `Rudy Browser_0.1.3_x64-setup.exe` (2,27 MB). Paket MSI gagal pada sesi ini karena WiX ICE validation membutuhkan Windows Installer service (`LGHT0217`/`LGHT0216`), sementara NSIS berhasil.

## [0.8.7] - 2026-11-28

### Added
- `desktop/src/strings.js` dan `desktop/test/strings.test.js`: kamus antarmuka Inggris dan Indonesia berisi 199 kunci dengan `translate`, fallback bahasa, dan interpolasi placeholder.
- `desktop/src/tab-model.js` dan `desktop/test/tab-model.test.js`: logika tab murni yang dipakai bersama oleh tampilan, mencakup tutup tab, siklus tab, urutan tab, buka ulang tab, dan payload sesi.
- `desktop/src-tauri/src/downloads.rs`: manajer unduhan dengan progres, jeda, lanjut lewat HTTP range, dan batal, beserta 25 unit test tanpa jaringan.
- Pilihan bahasa di Settings. Seluruh teks antarmuka, pesan status, dan dialog mengikuti bahasa terpilih dan tersimpan bersama pengaturan lain.
- Progres unduhan di daftar Downloads: persen, status, tombol jeda, lanjut, dan batal, termasuk state kosong, gagal, dan progres tak tentu saat ukuran tidak diketahui.
- Notifikasi permintaan izin situs dengan tombol Allow, sehingga permintaan berikutnya untuk origin dan jenis yang sama diberikan.

### Changed
- `desktop/package.json`, `desktop/src-tauri/tauri.conf.json`, `desktop/src-tauri/Cargo.toml`: versi 0.1.2 menjadi 0.1.3.
- `app/build.gradle`: `versionName` 0.8.6 menjadi 0.8.7 dan `versionCode` 18 menjadi 19.
- `README.md`: nomor versi Development disegarkan ke 0.8.7.
- `desktop/src-tauri/Cargo.toml`: dependency `reqwest` 0.13 dengan fitur `stream` dan `native-tls` untuk transfer unduhan terkelola.
- `desktop/src-tauri/build.rs`, `desktop/src-tauri/capabilities/desktop-shell.json`: mendaftarkan empat command unduhan baru.
- `desktop/README.md` dan `.github/workflows/desktop.yml`: dokumentasi bahasa, unduhan berprogres, notifikasi izin, dan catatan rilis diperbarui sesuai kemampuan baru.

### Removed
- `desktop/README.md`: klaim lama bahwa antarmuka hanya berbahasa Inggris, serta catatan bahwa unduhan tidak punya progres, jeda, atau batal.

## [0.8.6] - 2026-11-28

### Added
- `desktop/`: buka ulang tab tertutup dengan `Ctrl+Shift+T`, pengurutan tab lewat drag, dan perpindahan tab dengan `ArrowLeft`, `ArrowRight`, `Home`, serta `End` saat strip tab mendapat fokus.
- `desktop/src-tauri/src/main.rs`: command `browser_tab_move` dan helper `TabCollection::close` yang dipakai bersama oleh command tutup tab.
- `desktop/src-tauri/src/main.rs`: enam uji baru untuk pemilihan tab tetangga saat menutup tab dan pemindahan urutan tab.

### Changed
- `desktop/`: pemulihan sesi kini menyimpan judul halaman dan zoom tiap tab, bukan hanya URL.
- `desktop/package.json`, `desktop/src-tauri/tauri.conf.json`, `desktop/src-tauri/Cargo.toml`: versi 0.1.1 menjadi 0.1.2.
- `app/build.gradle`: `versionName` 0.8.5 menjadi 0.8.6 dan `versionCode` 17 menjadi 18.
- `README.md`: nomor versi Development disegarkan ke 0.8.6 dan perintah guard memakai Bun.
- `scripts/check-changelog.mjs`, `.github/workflows/changelog-guard.yml`: guard changelog dijalankan dengan Bun 1.4.2, bukan Node.
- `desktop/README.md`: dokumentasi buka ulang tab, pengurutan tab, navigasi panah, pemulihan judul dan zoom, serta batas bahasa antarmuka.

### Fixed
- `desktop/src-tauri/src/main.rs`: permintaan `window.open` sekarang dibuka pada tab yang memintanya, bukan pada tab yang kebetulan aktif saat event diproses.

### Removed
- `desktop/src-tauri/src/main.rs`: command `browser_current_url` dihapus karena tidak dipakai antarmuka, termasuk entri capability dan manifest permission-nya.

## [0.8.5] - 2026-11-27

### Added
- `desktop/`: tab strip dengan riwayat navigasi per tab, tab privat, pemulihan sesi, zoom native, find in page, tema gelap dan terang, panel Settings, serta izin per-origin.
- `desktop/src-tauri/src/main.rs`: command untuk tab, zoom, find, izin, hapus data situs, buka path unduhan, dan fullscreen.
- `desktop/test/`: pengujian untuk mesin pencari, tangga zoom, indikator keamanan, pengaturan, dan pemulihan sesi.
- `desktop/bun.lock`: lockfile Bun sebagai pengganti `package-lock.json` yang tidak pernah masuk repo.
- Tampilan error lokal saat halaman selesai dimuat sebagai halaman gagal webview, lengkap dengan aksi coba lagi.
- `scripts/check-changelog.mjs` dan `scripts/check-changelog.test.mjs`: guard yang menolak perubahan sumber tanpa entri CHANGELOG dan menolak versi changelog, Android, atau desktop yang tidak sinkron.
- `.github/workflows/changelog-guard.yml`: menjalankan guard pada pull request dan push ke `main`.

### Changed
- `README.md`: nomor versi Development disegarkan ke 0.8.5 dan perintah guard disebut pada bagian Build and tests.
- `app/build.gradle`: `versionName` 0.8.4 menjadi 0.8.5 dan `versionCode` 16 menjadi 17.
- `AGENTS.md`: penanda `[skip changelog]` didokumentasikan pada bagian 4.1 untuk commit yang entri changelog-nya sudah dibuat terpisah.
- `scripts/check-changelog.mjs` dan `.github/workflows/changelog-guard.yml`: pemeriksaan CHANGELOG bisa dilewati lewat penanda `[skip changelog]` pada pesan commit kepala, sementara pemeriksaan versi tetap berjalan.
- `desktop/package.json`, `desktop/src-tauri/tauri.conf.json`, `desktop/src-tauri/Cargo.toml`: versi 0.1.0 menjadi 0.1.1.
- `desktop/`: toolchain dari npm dan Node ke Bun 1.4.2, mencakup `bun install`, `bun run test`, dan `bun run build`.
- `.github/workflows/desktop.yml`: `actions/setup-node` diganti `oven-sh/setup-bun`, semua perintah npm menjadi bun, instalasi dependency memakai `--frozen-lockfile`, dan catatan rilis disesuaikan dengan fitur yang sudah ada.
- `desktop/README.md`: dokumentasi fitur baru, batasan deteksi gagal muat, dan perintah Bun.
- `desktop/.gitignore`: mengecualikan ikon hasil generate, permission hasil build, dan lockfile Cargo.

### Fixed
- `desktop/src-tauri/src/main.rs`: riwayat navigasi tidak lagi global sehingga tombol Back dan Forward mengikuti tab yang aktif, bukan tab terakhir yang memuat halaman.
- `desktop/src/main.js`: halaman yang gagal dimuat tidak lagi dibiarkan pada halaman error bawaan webview tanpa penjelasan.

## [0.8.4] - 2026-11-27

### Added
- `CHANGELOG.md` sebagai ledger perubahan tunggal untuk Android, desktop, dan dokumentasi.

### Changed
- `AGENTS.md`: aturan wajib pada setiap perubahan (CHANGELOG, versi, commit, README) dan standar koding modular serta scalable.
- `README.md`: nomor versi Development disegarkan ke 0.8.4 dan CHANGELOG ditautkan pada bagian Technical docs.
- `app/build.gradle`: `versionName` 0.8.3 menjadi 0.8.4 dan `versionCode` 15 menjadi 16.

## [0.8.3] - 2026-11-19

### Changed
- Toolbar menampilkan tombol Forward dan navigasi 3-tombol Android diaktifkan.

## [0.8.2] - 2026-11-19

### Fixed
- Home legacy tidak lagi muncul sebagai fallback saat pengguna sedang menelusuri halaman atau menekan Back.

## [0.8.1] - 2026-11-19

### Changed
- Rudy Design System v2 dengan UI edge-to-edge, modal dan Tab Manager yang diperbarui.

Entri 0.8.1 sampai 0.8.3 direkonstruksi dari riwayat commit `app/build.gradle`. Rilis sebelum 0.8.1 dibaca dari tag `v0.8.0-beta.db0f0e71` dan `v0.7.1-preview.67001288`.

# Rudy Browser — Android phone, tablet and TV browser

## Development 0.8.48 Beta: MCP & RTunnel secrets in Settings, opt-in Cloudflare quick tunnel, Firefox popup actions, browser profiles, touch gestures and TV remote navigation

[Rudy Browser 0.8.5 Beta](https://github.com/RudyCity/tv-browser) incorporates the overhauled Rudy Design System v2, modern edge-to-edge system bar insets (`.navigationBarsPadding()`), dynamic segmented Tab Manager, Unsplash-powered custom Home atmosphere with Speed Dial, and modernized dialogs.

VersionName 0.8.48 / versionCode 60; no native Chromium AAR is bundled. Every change is recorded in [CHANGELOG.md](CHANGELOG.md).

The redesigned chrome prioritizes webpage space, uses responsive TV controls with visible focus, and keeps tab selection and closing distinct. Compact layouts disclose secondary actions through the existing menu; the updated shell and menu copy support English and Indonesian. The existing customized home choices remain stored locally. Native build and physical input verification are pending.

Browser remote and keyboard shortcuts now use the public Android window callback, preserving normal dispatch for unhandled keys and the original window callbacks. Device input verification remains necessary.

The shared Android manifest now declares the standard `android.permission.ACCESS_NETWORK_STATE` permission. The Preview package, ABI policy, SDK support, and signing policy are unchanged. This correction is not a confirmed fix for the previously reported physical-device installer failure; build and installation verification are still pending.

### Local MCP beta (keep-alive with optional RTunnel)

Browser Tools > Local MCP starts a temporary loopback MCP endpoint (`127.0.0.1:<port>/mcp`) with an ephemeral 256-bit bearer (or an optional custom secret key saved via **Settings > MCP & TUNNEL** using Android Keystore AES-256-GCM on API 23+). On `gecko` and `preview` (WebView, API 26+, `arm64-v8a`/`x86_64`) builds packaged with the optional private [`RudyCity/rtunnel`](https://github.com/RudyCity/rtunnel) library (`0.2.1`, pinned `586f1091edf6138b63c05ec5a226531bcd0380dc`), users can start an opt-in Cloudflare quick tunnel (`trycloudflare.com`) directly from the panel or enable auto-start in Settings. Keep-alive across app switching is configurable in Settings (default on); background navigation remains blocked. An eligible normal example-domain HTTPS origin and optional user-prepared public excerpt (max 500 characters) require exact preview and one-time approval.

Build with RTunnel locally using either `-PrudyRtunnelDir=<path-to-rtunnel>/rtunnel` or `./gradlew :rtunnel:publishToMavenLocal --offline` from `RudyCity/rtunnel` (CI uses `RTUNNEL_REPO_TOKEN` when configured; otherwise builds fall back to a no-op bridge). See [Local MCP protocol and limitations](docs/LOCAL_MCP.md).

### Firefox extension popup actions

Open a normal HTTPS page, then Browser Options > Extensions & add-ons > Run extension action. Only installed, enabled Gecko WebExtensions are offered. Official Mozilla source and permission prompts remain required, and extension popups are isolated to their own origin. Home and private browsing do not offer this action. Chrome CRX remains unsupported.

On the Android 15 x86_64 QA emulator, the local permission-free fixture and signed TabQR 1.6 both rendered their real popups; the QR decoded to the current HTTPS page. Dismiss, disabled-action exclusion, uninstall, and switching back to the HTTPS tab passed. The ARM64 debug tester was built from the same source; physical-device acceptance remains untested.

### Profile management

Open Browser Tools → Profiles (phone/tablet) or browser menu → Profiles (TV).
Create up to seven additional profiles, give each a name and avatar color, then
switch with confirmation. Normal tabs restore their addresses, and bookmarks,
history, theme, desktop mode, Home shortcuts/wallpaper and extension settings stay profile-specific.
Default retains the original preferences and renderer storage unchanged.

Additional profiles require the installed System WebView's AndroidX WebKit
`MULTI_PROFILE` feature. They always use a named WebView profile; no fallback
to shared cookies or another engine is allowed. The original profile engine menu marks engines unavailable in the installed APK, checks real renderer startup before committing a switch and preserves the current tabs on failure. Other renderers and private Gecko
tabs are available only in the original profile. Legacy API-19 builds keep the
original profile only. Switching closes private tabs and unsubmitted forms.
System downloads are shared; application profiles are not device accounts or
password-protected user identities. Global browser storage clearing is disabled
while additional profiles exist. Delete only an inactive named profile with
confirmation; providers can reject deletion while loaded, so retry after a full
app restart. Provider/device support and physical UI acceptance require testing.

## Download / GitHub Pre-release (18 November 2026)

**[Rudy Browser v0.7.1 Development Preview](https://github.com/RudyCity/tv-browser/releases/tag/v0.7.1-preview.67001288)** contains three directly installable APK files, each built and verified on the **exact same source commit** `67001288ba57b64ec945194c37319e6d71d25078`.

- **GeckoView, Android 8.0+**: `RudyBrowser-GeckoView-Android8-debug.apk` (real Firefox GeckoView + extensions, API 26+).
- **Compose Preview, Android 5.0+**: `RudyBrowser-Preview-Android5-debug.apk` (System WebView + Material UI, API 21+).
- **Legacy, Android 4.4+**: `RudyBrowser-Legacy-Android4-debug.apk` (System WebView, API 19+, older TV compatibility).
- `SHA256SUMS.txt` lists hashes of the original APKs. No ZIP extraction is needed; use the direct APK release assets.

This repository is public: release assets can be downloaded without a GitHub account. **All three are developer/debug-signed pre-release builds, not production releases**. Physical-device and production-signing gates remain open. To publish another **tested** pre-release, run the `Publish Rudy Browser developer pre-release` workflow manually with the exact source SHA and run IDs of the successful APK, GeckoView, Compose emulator, and Android TV emulator CI workflows. The workflow will refuse to publish when any of the four runs are not green for that same commit.


**Public GitHub repository:** `RudyCity/tv-browser` (the repository slug is unchanged).
**Android app label:** Rudy Browser. **Android application ID:** `io.rudycity.tvbrowser`
(unchanged, so compatible installs can be upgraded rather than installed as separate apps).

The app adapts to **phone portrait/landscape**, **tablets** and **Android TV/TV boxes**.
There are three independently installable Android paths: **legacy System WebView**
(API 19+), **Compose Preview System WebView** (API 21+), and **real Mozilla GeckoView**
(API 26+, application ID `io.rudycity.tvbrowser.gecko159`). Gecko ships a
real Firefox rendering engine and Firefox WebExtensions; no Chromium AAR or
Chrome Web Store runtime is bundled. The Gecko flavor is a debug preview,
not an approved production release.

The 0.8.26 engine chooser hides standalone Chromium unless the independent renderer is actually packaged and available. The unverified separate companion and unsupported Chrome extension action are hidden. System WebView and Firefox GeckoView remain distinct, with no profile or login transfer.

### Save as PDF

Browser Tools → Save as PDF is enabled only for an active web page and a supported renderer. Firefox requires HTTPS and uses Android's document picker; System WebView uses Android printing. Home cannot be exported and unavailable printing or a pending export is explained instead of silently doing nothing. Physical device PDF export remains unverified.

### Firefox WebExtensions

Development candidate 0.8.27 (not distributed, popup rendering NO-GO): **Run extension action** inside Firefox WebExtensions while an HTTPS webpage is open. Only enabled actual Gecko browser/page actions are offered. The separate extension-owned popup closes on navigation, tab changes and dismissal; external popup navigation is blocked. Actual TabQR installation and picker passed; popup did not render in the Android 15 run. Diagnostic repeat on the exact cc68b61 candidate confirmed `ACTION_UPDATE` ×3, `PICKER_SHOWN`, `CLICK_DISPATCH`, then `CALLBACK_TIMEOUT`; no toggle callback or guard rejection. The failure precedes popup construction. Pinned Gecko 159 uses its mobile-window tracker for the active tab, checks action visibility, grants activeTab on the actual click and returns the extension popup URI; the app already calls session.setActive on resume. No definite cause or safe fix has been established. Controlled repeat used a separate local static popup fixture under debug assets only (no permissions, scripts or network). Actual install, HTTPS page and picker passed; trace ACTION_UPDATE_RUNTIME x2, ACTION_UPDATE_SESSION x1, PICK_SESSION_MERGED, CLICK_DISPATCH, CALLBACK_TIMEOUT, no toggle callback or popup paint. This reproduces the external TabQR failure before popup construction. Pinned Action.withDefault preserves the session override extension and dispatches the same global native event as the default action; runtime delegates are keyed by extension ID, not object identity. Next distinct QA: compare a debug-only runtime-default action click against merged selection while also requiring the current session action remains enabled, and a direct browser-owned toolbar action after regaining normal webpage focus. Do not bypass current-tab ownership or required consent. No user APK until actual popup lifecycle acceptance.

On the Gecko tester, use normal Firefox GeckoView mode → browser menu →
Extensions & add-ons. Mozilla's native add-on manager takes priority over
the Compose WebView add-on panel. It lists installed add-ons, provides explicit
enable/disable and confirmed uninstall, and supports a local bundled test
extension or a trusted direct HTTPS .xpi with Mozilla signature validation
and separate required-permission approval. A private tab cannot manage the
runtime-wide store. Chrome CRX and the Chrome Web Store are not supported.

### Native Chromium and Chrome Extensions — separate build route

The source-only [native Chromium build pipeline](native-chromium/README.md) is blocked pending independent source security review; its read-only preflight reports resource blockers and does not download anything. It pins a real
Chromium/Vanadium/Titanium source revision with Android Chrome Extensions support,
a locked CRX helper digest, a dedicated Android TV manifest patch and a native
APK validation gate. The source-only tests run in GitHub Actions; **the huge native
Chromium binary has not been compiled here and is NOT embedded in this APK**.
Until a genuine Chromium AAR is built, the native Chromium output is a **separate**
Android 10+ companion APK. Android 4.4–9 remains on System WebView. No automatic
native-to-WebView process recovery or Chrome Web Store support exists inside the
legacy APK.

### Optional engine downloads

For direct APK testers, prefer the smaller WebView Preview and an optional
separate Gecko APK. The verified 0.8.19 Preview APK is about 19 MB; the
0.8.21 Gecko ARM64 APK is about 215 MB. They are separate application IDs and
Android sandboxes, so credentials and sessions are not silently transferred.

An experimental **debug-only** Play Feature Delivery prototype is implemented
using the official [Play Feature Delivery SDK](https://developer.android.com/guide/playcore/feature-delivery/on-demand).
See [optional Gecko build and acceptance status](docs/GECKO_ON_DEMAND.md).
The native-only prototype keeps Gecko Java/provider and omni in base; base-only startup now passes. Local optional delivery still fails the Gecko native linker step, while actual Android PackageManager partial feature mounting starts Firefox. **Do not distribute this prototype**. Existing direct APK variants remain unchanged.

## Android target SDK compatibility

The Compose Preview targets Android 15 (API 35) while retaining Android 5.0+
(API 21+) device support. On Android 15, its existing browser controls stay
inside the visible system bars, display cutout and keyboard insets. AndroidX
back dispatch preserves browser navigation and full-screen exit. The optional
native Chromium companion remains visible only through its known package name.

Legacy retains target API 28 for older TV firmware; Gecko retains its separate
target API 36. These are debug preview builds. A newer target SDK is not a
guarantee of installation, Play Protect approval, Play Store policy compliance
or production signing. Do not disable Play Protect to install a blocked APK.

## Network security: modern Preview versus old TVs

The modern Compose Preview denies unencrypted HTTP pages, HTTP redirects,
popups and downloads; the manifest declares `usesCleartextTraffic=false`.
For older Android versions where WebView does not reliably honor this flag,
the Java browser controller also checks URL schemes, WebView main-frame
navigation and resource interception. **Legacy** remains explicitly
HTTP-compatible for old TV firmware; use HTTPS whenever available. Even in
Legacy, downloads over HTTP are blocked and plain-HTTP navigations warn.
This is a security milestone, not a completed release/security certification.
See [network security decisions](docs/NETWORK_SECURITY.md).

## Native Compose home screen (0.7.1)

The Preview's startup/empty browser home is now rendered using Jetpack Compose
and Rudy Material 3 tokens, with real actions for omnibox focus and four HTTPS
quick-access sites. The WebView stays behind the landing surface and remains
the renderer for all external websites. It reappears when the user navigates
to a website; Back to the internal homepage reveals Compose again. This
prevents an empty startup page if the emulator's old WebView renderer fails
to rasterize local HTML text. It **does not assert that webpage font raster
errors are fixed on that emulator**.

The 0.7.1 clean-install Preview uses a new package ID
`io.rudycity.tvbrowser.previewcompose071` to avoid debug signing conflicts
with previous 0.7.0 previews. Android 4.4/TV use the existing Java/WebView
home until their own UI and focus validation is complete.

## Kotlin + Jetpack Compose + Material 3 UI (0.7.0)

The phone/tablet **Preview** variant now uses Kotlin Jetpack Compose and
Material 3 to render the browser toolbar. The existing Java BrowserEngine,
popup/download approvals, WebView lifecycle, history, bookmarks, and extensions
remain owned by the same controller; the UI does not replace web content.

- Kotlin 2.1.20, Compose Compiler 2.1.20, Compose BOM 2025.05.01,
  Material 3, AndroidX Activity 1.9.3 lifecycle owners.
- Single-row omnibox on phones, extra navigation buttons on tablets,
  Material 3 overflow actions and slim loading indicator.
- Android 5.0+ (API 21+) Preview package:
  `io.rudycity.tvbrowser.previewcompose07`, installed separately so
  existing browser data is not touched.
- Android 4.4 (API 19–20) remains supported through the **legacy** Java
  toolbar; Android TV still uses large D-pad-focusable legacy controls
  until the Compose TV experience has real-device focus testing.
- If the optional Compose class is unavailable or fails to initialize,
  Java toolbar fallback remains visible, without replacing the engine.
- Real Gecko/WebView multi-tab is now implemented separately; independent embedded
  Chromium and Chrome .crx extensions are still not bundled.

See [Compose migration QA](docs/COMPOSE_MIGRATION.md).

## Chrome-inspired responsive browser UI (0.6.0)

The browser chrome is redesigned, **not the websites themselves**. A webpage
keeps its own colors and DOM without any injected "design system."

- **Phones under 600 dp** (320/360/390 included): one compact toolbar with Back,
  pill-shaped omnibox and overflow menu. No fake tab counter: true multi-tab
  management is available through the tab menu (independent renderer sessions).
  Go works through the Android keyboard action.
- **Tablets at 600 dp and wider:** a single toolbar adds Forward, Reload,
  Bookmark and optional Home/Extensions based on actual available width.
- **TV:** large, focusable D-pad buttons remain, with two rows on TV widths
  below 840 dp and one row on wider screens. The remote pointer still works.
- On phones/tablets, the old 26 dp always-visible footer is hidden. A 2 dp
  loading progress line appears only during navigation and disappears on finish.
  Errors are shown via a toast rather than being hidden in a footer.
- The omnibox displays the full URL while focused and the page hostname
  otherwise. The complete URL remains editable with one tap. Search or enter
  an address without losing text during overlapping page-load callbacks.
- Overflow groups frequent actions (Reload, Home, Forward, Bookmark,
  Extensions, Bookmarks, History) above advanced tools, engine settings,
  browsing data and native Chromium companion launcher.
- Rotation reparents existing controls without recreating active renderer sessions.
  Gecko includes HTML5 fullscreen viewport handling; the touch-device system bars
  remain visible outside fullscreen.
- Popup links and downloads still require explicit approval, and unsafe
  installer links remain blocked. The Gecko-only flavor declares runtime
  camera/microphone/location permissions, but a per-origin website prompt and
  Android OS grant are both required; other flavors remain unchanged.

**Visual implementation:** dark slate toolbar, low-contrast icon surfaces,
subtle pill-shaped omnibox, purposeful focus state and consistent touch sizes.
All screenshot QA on actual devices is pending.

## Previous phone and tablet behavior (0.5.0)

- Touch browsing, pinch zoom when supported by WebView, adaptive screen
  rotation and keyboard address entry; these functions remain supported.
- Original compact phone UI used two 56 dp toolbar rows and a persistent
  footer; this has been replaced to reclaim web viewport height.

## Native Chromium companion launcher (0.5.1)

When native Chromium is built and installed as a **separate APK** with package
ID io.rudycity.tvbrowser.chromium, open **Menu → Native Chromium + Chrome
Extensions**. The browser asks permission, then starts the companion only if
installed and supported by Android 10+. It deliberately does **not** transfer
the current URL, credentials or cookies to an unverified package. If missing,
you remain in Rudy Browser's System WebView. This is not automatic in-app
engine switching; the actual Chromium AAR embedder is still missing.

## Installing when Android reports "App not installed" (0.5.2)

Android rejects an APK update when the installed package has **a different
signing certificate**, even if the package ID and version are correct. Our
previous CI debug artifacts used ephemeral Android debug signing keys, so
their certificates were **not stable between build runs**. Do not uninstall
your old browser just to test a build.

The first **Rudy Browser Preview** APK used the package ID
`io.rudycity.tvbrowser.preview`. The 0.6 redesign preview now uses
`io.rudycity.tvbrowser.preview06`, intentionally different from both
the original browser and the earlier 0.5.x preview to avoid CI debug
signature conflicts. It installs **alongside** the existing
`io.rudycity.tvbrowser` without replacing its data. It intentionally
does not share cookies, bookmarks, settings or accounts with the old app.
The previous package continues to exist, with its same user data.

**Limit:** preview is still debug-signed using CI's per-run key. You can
install it freshly, but upgrading the same preview package from a later
CI run may again require uninstalling the preview. For reliable in-place
future upgrades, configure a persistent signing key via encrypted GitHub
Actions secrets (never commit a production private key). Until that is
configured, prefer testing independent clean-install previews.

For diagnostic ADB use, `adb install -r path/to/app.apk`. A
`INSTALL_FAILED_UPDATE_INCOMPATIBLE` response specifically confirms a
signature conflict. Different install errors (storage, SDK, security policy)
need separate fixes. Do not disable Play Protect or Android security checks.

## Browser features

- Back, forward, home, reload, address/search, bookmarks, recent history, WebView zoom,
  desktop user-agent toggle, clear cache/history, and controlled downloads
- Extension controls: built-in ad/tracker protection (request filtering plus cosmetic
  hiding of common ad containers), dark mode, site-scoped userscripts,
  TV navigation helper and HTML5 video controls
- Conditional renderer selection: Auto / Embedded Chromium (when genuinely present) /
  System WebView. **A Chrome browser APK is not an embeddable Chromium AAR.**
- Conservative popup confirmation displays source, destination host and full URL.
  Approved web popups can open a real tab within the device tab limit.
- Android restores normal tab addresses and the selected tab across process restarts.
  Home remains Home, and a requested address is saved before its page finishes loading.
  Private tabs are excluded; form contents and renderer back/forward stacks are not restored.

## Build and tests

Requires JDK 17 and the Android SDK. The committed Gradle wrapper pins Gradle 8.7 for the legacy root (Android Gradle Plugin 8.6.1, SDK Platform 35) and Gradle 9.3.1 for the modern `gecko-build` root (AGP 9.1.1, SDK Platform 37).

```sh
bash scripts/test-policy.sh
./gradlew --no-daemon testLegacyDebugUnitTest assembleLegacyDebug
# app/build/outputs/apk/legacy/debug/app-legacy-debug.apk
```

Before committing, `git diff --name-only HEAD | bun scripts/check-changelog.mjs`
verifies the rules in `AGENTS.md` section 4: changed source files need a
CHANGELOG entry, and the top changelog version must equal `versionName`.
A commit whose entry already landed in a separate commit may add
`[skip changelog]` to its message; the version checks still run.
The same check runs in CI as the `Changelog guard` workflow.

CI builds the API 19+ WebView fallback and uploads the
`rudy-browser-legacy-debug-apk` artifact. Optional Chromium builds require
`app/libs/chromium-engine.aar` passing `scripts/check_chromium_aar.py`.

For sideloading:

```sh
adb install -r app/build/outputs/apk/legacy/debug/app-legacy-debug.apk
```

The debug APK is **not** a signed production release. A Play Store release requires an
appropriate updated target SDK, policy review, signing and device compatibility checks.
Old system WebView/TLS/DRM/codec limitations cannot be fixed just by changing the app name.

## Technical docs

- [Changelog and release history](CHANGELOG.md)
- [Chromium engine integration](docs/CHROMIUM_ENGINE.md)
- [Native Chromium + extension source/build pipeline](native-chromium/README.md)
- [Extension scope and limitations](docs/EXTENSIONS.md)
- [Implementation, test and release status](docs/VERIFICATION.md)
- [Rudy Material 3 Design System](docs/RUDY_DESIGN_SYSTEM.md)

## Device QA before release

Check 320 dp and 390 dp portrait, narrow landscape, 600–839 dp tablets, 840+ dp
tablets and Android TV with D-pad; verify address entry and IME, orientation changes,
back stack, popup default Block, download confirmation, fullscreen video, and TV pointer.


## Desktop application (Rust + Tauri 2)

Rudy Browser Desktop is a separate **Rust + Tauri 2** application that uses native
operating-system webviews: WebView2 on Windows, WebKitGTK on Linux and WKWebView
on macOS. The Android Kotlin/Java applications, package IDs and build pipelines
remain separate and unchanged.

The desktop target does **not** use Electron or bundle Chromium. Its native
multi-webview layout keeps the local browser chrome separate from remote page
content; remote content does not receive the local Tauri command capability.

- Windows CI bundles: NSIS installer and MSI.
- Linux CI bundles: AppImage and Debian package.
- macOS CI bundle: DMG (unsigned CI build).
- Desktop artifacts are uploaded to the corresponding GitHub Actions run; this
  workflow does not publish a GitHub Release.

See [desktop setup, implementation status and platform support](desktop/README.md)
and the [Rust + Tauri desktop workflow](.github/workflows/desktop.yml).

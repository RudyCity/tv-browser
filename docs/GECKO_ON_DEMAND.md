# Gecko optional engine: debug-only delivery experiment

**NO-GO for distribution.** The opt-in package is an isolated QA experiment,
not an update to the existing browser or an installable tester for users.

## 0.8.24 final-guard diagnostic

Distribution remains **NO-GO** for actual Play on-demand use. The 0.8.24
final-guard debug AAB with QA-only native-path logging was rebuilt, signed
and tested. Its SHA-256 was
4ce446e62b24715eb45fb04ad303e17664e65de42aaf4a9b2fff07a9626de500.
88/88 unit tests and the 39-library byte-integrity gate passed. The same
six signed x86_64 split files (package .ondemandqa, code36) were used for
both local Feature Delivery simulation and Android package-manager testing.
All six signatures and 16 KiB ZIP alignment verified; the native feature
split matches all 13 pinned x86_64 AAR library bytes. The runtime evidence belongs to the exact 0.8.24 diagnostic AAB; temporary QA path logging was removed from tracked source after the comparison.

| Test | Registered package splits | Native paths (app/activity/Gecko classloaders) | Result |
|---|---|---|---|
| Initial base only | en, x86_64, xxhdpi configs | all three mozglue/gkcodecs/xul null | WebView active, Firefox optional; cancel left splits unchanged |
| Local bundletool simulation after consent and cold restart | same three configs, no feature mount | all three libraries resolved in app-private SplitCompat extracted native-libraries directory | installed=true and process cold-start succeeded; final guard does not authorize Gecko from this state. Emulator process vanished while reopening engine chooser; post-restart chooser completion not tested |
| Native PackageManager partial install on exact same base in fresh owned AVD | feature + feature x86_64 config added, base configs retained | all three libraries resolve from registered feature config APK !/lib/x86_64/ | explicit Firefox selection active; same PID alive and crashhelper, GPU, two Gecko sandboxed tab processes; current PID crash log empty |

The supported Android partial package installation used the equivalent of
PackageInstaller SessionParams.MODE_INHERIT_EXISTING (ADB install-multiple
-p for the exact named disposable QA package), adding only the two signed
feature APKs and retaining the initial base. This verifies actual package
manager mounting, not a Google Play network download. The partial install
test ran after restarting the owned read-only emulator once following its
unexpected exit; no other app/device or user data was affected. Emulator
was stopped after the observed result.

Pinned native metadata explains the distinction: libxul.so DT_NEEDED
contains libgkcodecs.so, libnss3.so, liblgpllibs.so and libmozglue.so;
libgkcodecs.so itself requires libmozglue.so. The three tested libraries
have no DT_RUNPATH/RPATH entries. Pinned GeckoLoader uses Gecko's class
loader, then application context loader fallback, and derives
MOZ_ANDROID_LIBDIR from the resolved libmozglue.so parent. Merely finding
individual extracted files therefore does not prove dependency namespace
resolution; the prior local simulation crash showed this. No custom
preloading, linker flags, provider changes, or remote code were added.

Real Play-based native split mounting, custom-format clipboard, full
rendering/profile regression and physical ARM64 remain untested. Keep
the release flag disabled and use the existing separate browser tester
if needed. The observed base size tradeoff remains approximately
34.1 MB +75.5 MB optional compressed ARM64 bundletool estimates, not
measured Play download sizes.

Primary source for the partial installation mode:
https://developer.android.com/reference/android/content/pm/PackageInstaller.SessionParams

## 0.8.24 native-only feature follow-up

Still **NO-GO for distribution**. Original GeckoView Java code, manifest
(including the unmodified nonexported clipboard provider) and omni.ja
remain in base. Only the 13 native libraries per supported ABI go into
the Android-managed on-demand feature. The build verifies the pinned AAR
SHA-256 and copies the libraries without altering their bytes. GeckoThread
uses Context.getPackageResourcePath() for omni, which is why omni stays in base.

Actual signed 0.8.24 QA bundle (before final platform-mount guard) passed the native-feature integrity check:
39 byte-identical native libraries only in feature, original omni byte-identical
in base, and the original clipboard provider class defined in base/classes8.dex.
Synthetic ARM64 bundletool estimates: initial base 34,103,088 bytes,
base + feature 109,565,511 bytes, marginal feature 75,462,423 bytes.
These are not actual Play transfer measurements.

Owned offline API35 x86_64 QA results:
- Base-only package installation and cold start succeeded. The actual UI
  showed System WebView active, Firefox optional. Cancel returned to home
  with only initial base/config splits installed.
- Explicit local testing install produced SplitCompat verified feature
  and config APKs and extracted genuine libxul, libmozglue and libgkcodecs.
  After restart, the engine chooser still showed WebView active, but Firefox
  was available. Explicit selection then caused a genuine Gecko thread crash:
  dlopen libxul needed libgkcodecs, not found in linker namespace clns-7,
  despite the library being present in SplitCompat storage.
- Separate diagnostic: six exact signed base+feature APK splits verified and
  installed together by Android PackageManager. PM reported both feature
  and x86_64 feature ABI split. Cold start passed, explicit Firefox selection
  displayed Firefox GeckoView active with same PID alive/top-resumed and
  no fresh Gecko crash during the observation. This is **preinstalled split
  startup**, not on-demand local testing or actual Play delivery.
- Custom-format clipboard/browser rendering, error/restart regression and
  physical ARM64/Play delivery remain unverified.

The follow-up guard requires the actual Android mounted module in
ApplicationInfo.splitNames as well as installedModules and library
availability. Simulated local delivery alone is insufficient to activate
Gecko. Never bypass a linker namespace, manually preload arbitrary shared
libraries, or relax clipboard provider/security behavior to make a demo.
The final guard compiled and passed unit tests, but was not rebuilt as an AAB or runtime-tested after emulator handoff. The QA-only build flag and distribution NO-GO remain.

Run the native-only integrity check with the original AAR:

    python scripts/check_gecko_native_feature.py path/to/debug.aab path/to/original-gecko.aar

The previous whole-feature package layout check remains a historical
0.8.23 diagnostic, not the native-only gate.

## 0.8.23 architecture and actual evidence

The modern Gradle root with -PrudyOnDemandGecko=true builds a separate
io.rudycity.tvbrowser.ondemandqa debug AAB, API29+, target36. It retains System
WebView as the initial engine and supplies genuine GeckoView 159 as
gecko_feature, using Google's Feature Delivery 2.1.0 SDK. No external code
download or custom installer is implemented. The feature request is explicit,
and a delivery result does not switch the active renderer. Normal Preview
and Gecko package identities, profile defaults and dependency graph remain
unchanged. No release build variant is enabled for this experiment.

Official Google bundletool 1.18.3 validate and jarsigner verification passed
for the debug AAB generated on 2026-12-30. The archive contains no Gecko
libxul/libmozglue/omni.ja in base; actual feature carries those resources
and supported ARM64, ARM32 and x86_64 native libraries.

For a synthetic ARM64 device specification (API35, density/languages copied
from the QA emulator), bundletool estimated compressed transfer size:

- Initial base: 15,699,120 bytes (~15.7 MB).
- Base + optional feature: 109,524,797 bytes (~109.5 MB).
- Marginal feature: 93,825,677 bytes (~93.8 MB).

These are bundletool estimates, not observed Google Play download sizes.
The actual uncompressed local-test APK file sums are 59,388,701 bytes base
and 201,224,826 bytes feature. All eight ARM64 split APKs passed apksigner
verification with the same debug certificate. No physical ARM64 test ran.

On the owned offline API35 x86_64 emulator, official bundletool local testing
installed the base and configuration splits only, not gecko_feature.
The app failed before its Activity could appear:

    Unable to get provider org.mozilla.gecko.GeckoClipboardContentProvider
    ClassNotFoundException

Both generated base-master and gecko_feature-master APK manifests declare
this unmodified nonexported clipboard provider with grantUriPermissions.
AGP merges the feature provider into base; Android eagerly attempts to
instantiate missing Gecko Java classes. Therefore base launch, consent/cancel,
optional installation, and real Gecko startup are not verified. No live
Play download, Play upload, external browser/account, or clipboard access
was tested. The owned emulator was stopped.

## Release gate

Build only in the canonical checkout for QA:

    gradle -p gecko-build -PrudyOnDemandGecko=true :app:bundleGeckoDebug

Use Google's official bundletool local-testing workflow. The signed local
split set is not a direct APK installer for users. Test the archive layout:

    python scripts/check_gecko_delivery_bundle.py path/to/debug.aab

Always also pass --base-apk and --aapt with the generated base-master APK
and SDK aapt executable; this checks the known eager-provider startup gate.
The exact prototype fails that check, therefore do not deliver the bundle or
its APK splits. No component was disabled, exported, removed or replaced.

## Viable next step

The official GeckoView distribution is a single self-contained Maven AAR.
Current pinned Gradle metadata publishes the same AAR for API and runtime:
it does not expose independent Java/provider and native engine feature
artifacts. Mozilla's split APK native-loading fixes do not prove that
eager providers can be absent from the initial APK. A future supported
module architecture must keep the original provider and all required
Java/component classes available at base startup, then safely package native
libraries and assets as Android-managed splits. It must preserve clipboard
URI safety, native child process sandboxing, extension permissions and startup
across actual install/cancel/error and process recreation. Do not rewrite
provider semantics or use arbitrary sideloaded DEX/so files.

Until a supported split architecture passes those tests, use the existing
small WebView Preview APK and the optional separate Gecko tester. Separate
package sandbox means no cookie/profile migration or same-app engine switch.

## Primary sources

- https://developer.android.com/guide/playcore/feature-delivery/on-demand
- https://mozilla.github.io/geckoview/consumer/docs/geckoview-quick-start
- https://bugzilla.mozilla.org/show_bug.cgi?id=1529082
- https://issuetracker.google.com/issues/257765153

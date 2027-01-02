# AGENTS.md — Workspace Rules

Dokumen ini WAJIB dipatuhi oleh setiap agent/AI (Master Agent, Subagents, Swarm Workers, atau CLI Bridges) yang bekerja pada project ini.

## 1. Aturan Wajib Skill (Mandatory Skills)
Setiap pengerjaan tugas di project ini WAJIB memuat dan menerapkan:
1. **Instruction Fidelity**: Gunakan dan terapkan `/instruction-fidelity` (`C:\Users\USER\.gemini\config\skills\instruction-fidelity\SKILL.md`) untuk setiap pengerjaan tugas, investigasi, implementasi, perbaikan bug, refactoring, audit, dan delegasi subagent.
2. **Anti-Slop**: Gunakan dan muat `/antislop` (`C:\Users\USER\.gemini\config\skills\antislop\SKILL.md`) untuk mencegah generic AI fluff/slop pada kode, komentar, dan konten.
3. **Frontend Taste**: Gunakan dan muat `/design-taste-frontend-v1` (`C:\Users\USER\.gemini\config\skills\design-taste-frontend-v1\SKILL.md`) untuk seluruh pekerjaan UI/UX, frontend, styling, layout, dan desain.

## 2. Environment & CLI Rules
- Selalu gunakan `;` sebagai pengganti `&&` dalam command PowerShell di sistem operasi Windows.

## 3. Deteksi Agent Lain & Perlindungan Perubahan (Concurrent Agent Protection)
- **Mandatory Git Status Preflight**: Selalu jalankan `git status` sebelum memodifikasi atau membuat file.
- Jika terdapat file uncommitted atau untracked yang tidak Anda buat, **asumsikan ada agent lain yang sedang aktif bekerja di workspace**.
- **DILARANG KERAS** menjalankan `git restore`, `git checkout .`, `git clean -fd`, atau menimpa perubahan milik agent lain.
- **DILARANG KERAS** menggunakan blanket staging seperti `git add .` atau `git add -A`. Hanya stage file yang secara spesifik Anda kerjakan.

## 4. Wajib pada Setiap Perubahan: CHANGELOG, Versi, Commit, README
Satu perubahan tidak dianggap selesai sebelum keempat hal di bawah ini dikerjakan dalam commit yang sama.

### 4.1 CHANGELOG
- `CHANGELOG.md` di root adalah ledger perubahan tunggal, format [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).
- Setiap commit wajib menambah entri di bawah versi terbaru: tanggal (`YYYY-MM-DD`), kategori `Added` / `Changed` / `Fixed` / `Removed`, file yang berubah, dan alasan perubahannya.
- Entri ditulis dari sudut pandang pengguna atau maintainer, bukan salinan pesan commit.
- Pengecualian tunggal: penanda `[skip changelog]` pada pesan commit, hanya bila entri untuk perubahan tersebut sudah dibuat pada commit terpisah. Alasan wajib ditulis di badan commit.

### 4.2 Versi
- Versi proyek mengikuti `versionName` Android di `app/build.gradle`. Setiap perubahan menaikkan patch, `versionCode` naik satu, dan keduanya diubah bersama.
- Build desktop memakai versi sendiri: `desktop/package.json` dan `desktop/src-tauri/tauri.conf.json` wajib selalu bernilai sama. Naikkan hanya bila kode desktop ikut berubah.
- Tag rilis mengikuti riwayat repo: `v<versi>-beta.<sha>` untuk Android dan `desktop-v<versi>` untuk desktop. Tag dibuat setelah commit versi, tidak sebelumnya.

### 4.3 Commit
- Format Conventional Commits: `type(scope): ringkasan imperatif`, contoh `fix(desktop): keep download path on retry`.
- Satu commit satu perubahan logis. Refactor besar dipisah dari perubahan perilaku.
- Commit yang menaikkan versi wajib menyebut versi barunya di ringkasan, contoh `...; bump 0.8.4`.
- Hanya stage file yang dikerjakan sendiri (lihat bagian 3). Dilarang `git add .` atau `git add -A`.

### 4.4 README
Perbarui `README.md` pada commit yang sama bila perubahan menyentuh salah satu dari ini:
- cara build, menjalankan, atau menguji
- fitur, varian, atau batasan yang sudah didokumentasikan
- nomor versi yang disebut di README
- dokumen baru yang perlu ditautkan

## 5. Standar Koding: Modular & Scalable
Struktur modul yang ada (`app/`, `compose-ui/`, `engine-api/`, `engine-gecko/`, `desktop/src/`, `desktop/src-tauri/`) adalah batas yang sudah ditetapkan. Aturan berikut mengikat penambahan kode baru.

### 5.1 Batas modul
- Satu file, kelas, atau modul memegang satu tanggung jawab. Bila sebuah file mulai menangani dua hal, pecah dulu sebelum menambah fitur.
- Arah dependensi searah: UI bergantung pada `engine-api`, bukan pada internal engine. Import silang yang membalik arah ini dilarang.
- API publik modul dijaga minimal dan stabil. Detail internal tidak diekspor.

### 5.2 Skalabilitas
- Tidak ada global mutable state baru. Dependensi masuk lewat parameter, constructor, atau command Tauri yang sudah ada.
- Konfigurasi berasal dari satu sumber (`gradle.properties`, `package.json`, environment), bukan path atau angka yang di-hardcode di banyak tempat.
- Logika yang dipakai dua kali atau lebih diekstrak ke helper atau modul, bukan disalin.
- Perubahan signature publik wajib memperbarui semua call site dan dicatat di CHANGELOG bagian `Changed`.

### 5.3 Kualitas
- Setiap modul baru wajib punya unit test di lokasi yang sudah dipakai (`desktop/test/`, `app/src/test/`).
- Dilarang stub, `TODO`, atau placeholder yang menggantikan implementasi.
- Komentar menjelaskan alasan yang tidak terbaca dari kode, bukan mengulang isi baris.

## 6. Standar Referensi Desain UI/UX
Gunakan referensi berikut sebagai standar rujukan utama untuk pekerjaan UI/UX, frontend, dan web design:
- [jiro.build](https://jiro.build): 1,400+ designs (MCP `https://mcp.jiro.build`) untuk komponen, bento blocks, dan layout modern.
- [designspells.com](https://designspells.com): Referensi micro-interactions, delight moments, dan fluid spring physics.
- [styles.refero.design](https://styles.refero.design): Real color and type systems, token palet warna nyata dari real products.
- [supahero.io](https://supahero.io): Referensi layout hero section dan value-prop visual framing.
- [mobbin.com](https://mobbin.com): Referensi real app flows, UX journeys, onboarding, dan state transitions.
- Panduan lengkap: skill `curated-design-references` (`C:\Users\USER\.gemini\config\skills\curated-design-references\SKILL.md`).

## Firefox extension ownership (0.8.21)
- Route by renderer capability before choosing Compose/native presentation: real Firefox WebExtensions must never be represented by WebView script toggles.
- Only the active normal Gecko tab may manage the runtime-wide add-on store and own its permission prompt delegate. Reject stale dialog actions, deny incomplete prompts on tab switch/activity pause, and leave private mode unchanged.
- Keep direct HTTPS XPI source validation and Mozilla signature/permission prompts. Test only the bundled harmless fixture on owned offline devices; never claim Chrome CRX/Web Store support.

## Profile ownership (0.8.19)
- Preserve the original `tv_browser` preference file and existing renderer storage; never read, clone or migrate authentication cookies between profiles.
- Named profiles require actual WebView `MULTI_PROFILE` support and bind before any renderer access. Every popup and cookie/storage operation must use the owning profile; no shared-engine fallback.
- Home state, tab snapshots, history, bookmarks and renderer preferences are profile-bound. Reject stale callbacks from destroyed tabs. Reset draft UI on switching and keep system downloads shared.
- Only explicit confirmation may delete an inactive named profile; never delete the default. Provider failure must retain registry metadata; global clearing is disabled while profiles coexist.
- Unit identity tests, native provider fixture tests, and physical install/interaction are separate evidence.

## Gesture ownership (0.8.17)
- Use browser-owned edge rails, never an overlay or event interceptor on the renderer. Respect system/mandatory gesture insets, one pointer and directional threshold; no exclusion rectangles. Preserve explicit accessible controls and TV D-pad.
- Header-only downward dismissal is opt-in for ordinary sheets; preserve drafts and exclude permission/security/payment prompts. Row swipe only reveals an app-owned action; require explicit confirm before closing/deleting. Never auto-delete system downloads.
- Test cancel, short/diagonal/reversed drag, duplicate completion, fullscreen, scrolling and accessibility independently. Native build and physical input acceptance are separate.

## On-demand engine experiment (0.8.23)
- Optional signed Gecko feature delivery is debug-only and opt-in. Keep normal Preview and Gecko APKs independent. Do not enable a release or distribute the experimental split set.
- The real base-only API35 test fails at the eager GeckoClipboardContentProvider before feature DEX exists. Keep the original nonexported provider and URI permission behavior intact; no disabling/removal/replacement to make base launch.
- AAB/split signing and archive layout are not runtime acceptance. Require base provider/manifest gate, real base-only launch, explicit cancel/error/install, genuine native Gecko startup, sandbox/clipboard/extension regression and process restart tests. Never claim Play download based on bundletool local testing.

- 0.8.24 native-only follow-up: provider/Java/omni stay unmodified in base; 39 SHA-verified native libs remain feature-only. Local SplitCompat extraction is NOT a platform-mounted split. Require actual mount + loader availability and never bypass the native linker or alter clipboard security. Base startup and preinstalled split startup do not prove real Play on-demand delivery.

- 0.8.24 final-guard native path diagnostic: preserve exact tested QA AAB/split identities, compare registered splitSourceDirs and classloader native paths; local simulation resolves extracted app-private files, platform partial mount resolves signed split APK entries. Temporary QA path logging must not ship; no arbitrary library preload or linker bypass. Partial PM mount is not real Play on-demand acceptance.

## Local MCP ownership (0.8.29)
- The prototype is default-off, foreground modal only, loopback-bound and authenticated with an ephemeral per-session bearer. Stop on panel closure, Activity pause and destroy; revoke one-shot shares on navigation or tab switching.
- Never expose a remote listener, tunnel, browser automation, credentials, cookies, arbitrary DOM/JS, account data or cross-app actions. The read-only example-origin fixture is deliberately allowlisted; widening it requires a separate public-visibility and consent/security review.
- Verify JSON-RPC/MCP contracts and negative auth/Host/Origin tests on actual local sockets in host and Android instrumentation; distinguish live UI share, physical device and actual MCP client pairing from synthetic fixtures. No secrets in logs or screenshots.

## Local MCP review beta (0.8.30)
- Only one IANA HTTPS root proposal at a time. A tool request never opens or fetches a page. On explicit Open & stop, validate same foreground normal owner and exact proposal, revoke listener first, then use normal browser navigation. Decline clears it. No automatic navigation or remote mutation.
- Excerpts are manually entered/pasted and exactly previewed, bounded to 500 characters, labelled untrusted, never executed. Bind consent to page generation and owner, deny stale context, and consume the approved data once. Keep all private/browser-derived data excluded.
- Offline panel QA may use an explicitly synthetic page and recording callback, but never claim a completed network load or Dot pairing from that fixture.

## RTunnel MCP integration (0.8.47)
- User-authorized revision for `gecko` and `preview` (WebView) flavors: integrates private `github.com/RudyCity/rtunnel` (`:rtunnel`, pinned commit `586f1091edf6138b63c05ec5a226531bcd0380dc`, version `0.2.1`) as an opt-in, default-off Cloudflare quick tunnel forwarding to the active `LocalMcpServer` loopback port. `legacy` (API 19) stays on the no-op bridge; `onDemandGecko` stays excluded.
- Keep `Authorization: Bearer` 256-bit constant-time auth, `Origin` rejection, `POST /mcp` only, allowlisted `example.com`/`example.org`/`example.net` review rules, and no automatic browsing/cookies/DOM extraction. Only the active `trycloudflare.com` hostname parsed from `TunnelService.currentStatus()` may be allowlisted as `Host`.
- Keep `LocalMcpServer` and `TunnelService` alive across `MainActivity.onPause()` while running; still block navigation execution while `activityPaused` is true and stop both server and tunnel on explicit Stop or `MainActivity.onDestroy()`.
- Never commit private credentials or tokens (`RTUNNEL_REPO_TOKEN` is CI-only). Document that bundled Android `cloudflared` is unofficial and only covers `arm64-v8a` and `x86_64`.

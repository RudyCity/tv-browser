# Changelog

Semua perubahan penting pada proyek ini dicatat di file ini.
Format mengikuti [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) dan penomoran mengikuti [Semantic Versioning](https://semver.org/).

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

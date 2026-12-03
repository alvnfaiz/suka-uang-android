# Suka Uang iOS

Proyek Flutter awal untuk memvalidasi build iOS. Fitur celengan, cashflow, saham, dan akun belum dipindahkan dari aplikasi Android.

## GitHub Actions

- Jalankan `./scripts/release.ps1 -AndroidProject ../android` dari Windows setelah mengatur `SUKA_UANG_API_URL`, Android SDK, Gradle, dan login GitHub CLI. Jika Gradle tidak ada di PATH, gunakan `-Gradle` dengan path ke `gradle.bat`.
- Skrip membangun APK Java lokal, mengunggahnya dengan SHA-256 ke draft release, lalu melakukan push ke branch `release`. Gunakan commit Flutter baru untuk rilis berikutnya dan naikkan version code APK sebelum mendistribusikan pembaruan Android. APK memakai signing debug proyek yang digunakan pada distribusi sebelumnya.
- Hanya push ke `release` yang menjalankan Actions. GitHub memeriksa draft Android sebelum memulai runner macOS. Jika draft tidak cocok atau belum lengkap, jalankan rilis dari skrip lokal. Push branch lain, pull request, dan push tag tidak memicu build.
- GitHub memeriksa checksum dan mempublikasikan APK Android serta IPA iPhone bersama-sama. IPA juga tersedia di Artifacts pada workflow run.

## Build lokal

Gunakan Flutter 3.50.1. Dari direktori ini jalankan `flutter pub get`, `flutter analyze`, dan `flutter test`. Build iOS membutuhkan macOS dan Xcode. Jalankan `flutter build ios --simulator --debug --no-codesign` untuk menghasilkan `build/ios/iphonesimulator/Runner.app`.

## Pasang di iPhone dari Windows

Unduh `SukaUang.ipa` dari GitHub Releases atau ekstrak dari ZIP di tab Actions. Gunakan [Sideloadly](https://sideloadly.io/) atau [AltStore Classic](https://faq.altstore.io/altstore-classic/how-to-install-altstore-windows) untuk menandatangani dan memasang IPA memakai Apple Account gratis. Aktifkan Developer Mode di Pengaturan → Privasi & Keamanan jika diminta. Jika iPhone meminta kepercayaan profil pengembang, buka Pengaturan → Umum → VPN & Manajemen Perangkat. Perbarui tanda tangan sebelum masa berlaku tujuh hari berakhir.

## Konfigurasi TestFlight opsional

Workflow rilis menggunakan sideload. Langkah berikut disimpan untuk jika TestFlight diaktifkan kembali.

Gunakan akun Apple Developer Program. Daftarkan bundle ID `id.biz.afz.sukauang` dan buat aplikasi Suka Uang dengan ID tersebut di App Store Connect.

Pada GitHub, buat environment `testflight` dan batasi deployment ke branch `release`. Tambahkan variable `IOS_TEAM_ID` dan secrets berikut.

| Secret | Isi |
| --- | --- |
| `IOS_DISTRIBUTION_P12` | Sertifikat Apple Distribution beserta private key dalam berkas .p12, dikodekan Base64 |
| `IOS_DISTRIBUTION_PASSWORD` | Kata sandi ekspor .p12 |
| `IOS_PROVISIONING_PROFILE` | Profil App Store untuk bundle ID di atas dan sertifikat yang sama, dikodekan Base64 |
| `ASC_KEY_ID` | Key ID dari team API key App Store Connect dengan izin upload build |
| `ASC_ISSUER_ID` | Issuer ID dari API key tersebut |
| `ASC_PRIVATE_KEY` | Isi utuh berkas .p8, termasuk baris pembuka dan penutup |

Setelah build pertama diproses, buat grup pengujian internal di App Store Connect, tambahkan akun penguji dan pilih build. Aktifkan distribusi otomatis untuk grup bila ingin menerima build berikutnya. Buka undangan di iPhone dan instal Suka Uang dari TestFlight.

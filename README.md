# Suka Uang iOS

Proyek Flutter awal untuk memvalidasi build iOS. Fitur celengan, cashflow, saham, dan akun belum dipindahkan dari aplikasi Android.

## GitHub Actions

- Jalankan `./scripts/release.ps1 -AndroidProject ../android` dari Windows setelah mengatur `SUKA_UANG_API_URL`, Android SDK, Gradle, dan login GitHub CLI. Jika Gradle tidak ada di PATH, gunakan `-Gradle` dengan path ke `gradle.bat`.
- Skrip membangun APK Java lokal, mengunggahnya dengan SHA-256 ke draft release, lalu melakukan push ke branch `release`. Gunakan commit Flutter baru untuk rilis berikutnya dan naikkan version code APK sebelum mendistribusikan pembaruan Android. APK memakai signing debug proyek yang digunakan pada distribusi sebelumnya.
- Hanya push ke `release` yang menjalankan Actions. GitHub memeriksa draft Android sebelum memulai runner macOS. Jika draft tidak cocok atau belum lengkap, jalankan rilis dari skrip lokal. Push branch lain, pull request, dan push tag tidak memicu build.
- Setelah build iOS dan pemeriksaan kedua checksum lulus, GitHub melengkapi draft dan mempublikasikan APK Android serta ZIP iOS Simulator bersama-sama. Tiap commit rilis punya tag sendiri untuk menyimpan riwayat kedua artefak.

## Build lokal

Gunakan Flutter 3.50.1. Dari direktori ini jalankan `flutter pub get`, `flutter analyze`, dan `flutter test`. Build iOS membutuhkan macOS dan Xcode. Jalankan `flutter build ios --simulator --debug --no-codesign` untuk menghasilkan `build/ios/iphonesimulator/Runner.app`.

## Distribusi iPhone

Build ini untuk simulator. Untuk TestFlight, daftarkan bundle ID `id.biz.afz.sukauang` pada akun Apple Developer, siapkan signing, buat arsip iOS perangkat, lalu ekspor atau unggah melalui App Store Connect. Sertifikat dan kredensial dimasukkan melalui pengaturan akses GitHub Actions jika distribusi itu diotomasi nanti.

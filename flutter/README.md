# Suka Uang iOS

Proyek Flutter awal untuk memvalidasi build iOS. Fitur celengan, cashflow, saham, dan akun belum dipindahkan dari aplikasi Android.

## GitHub Actions

- Push ke branch `flutter` atau pull request yang menargetkan branch `flutter` membangun aplikasi pada runner macOS. Ambil ZIP di bagian **Artifacts** pada halaman run.
- Push tag dengan awalan `ios-v` mempublikasikan ZIP simulator dan checksum ke GitHub Releases sebagai prerelease pada repositori ini.

## Build lokal

Gunakan Flutter 3.50.1. Dari direktori ini jalankan `flutter pub get`, `flutter analyze`, dan `flutter test`. Build iOS membutuhkan macOS dan Xcode. Jalankan `flutter build ios --simulator --debug --no-codesign` untuk menghasilkan `build/ios/iphonesimulator/Runner.app`.

## Distribusi iPhone

Build ini untuk simulator. Untuk TestFlight, daftarkan bundle ID `id.biz.afz.sukauang` pada akun Apple Developer, siapkan signing, buat arsip iOS perangkat, lalu ekspor atau unggah melalui App Store Connect. Sertifikat dan kredensial dimasukkan melalui pengaturan akses GitHub Actions jika distribusi itu diotomasi nanti.

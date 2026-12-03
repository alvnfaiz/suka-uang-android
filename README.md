# Suka Uang iOS

Proyek Flutter awal untuk memvalidasi build iOS. Fitur celengan, cashflow, saham, dan akun belum dipindahkan dari aplikasi Android.

## GitHub Actions

- Push ke branch `release` membangun aplikasi di runner macOS. Push ke branch lain, pull request, dan push tag tidak memicu build.
- Setelah build dan pemeriksaan checksum berhasil, workflow membuat atau memperbarui prerelease `ios-v<versi>` berdasarkan `pubspec.yaml`. Aset ZIP dan checksum diperbarui jika versinya sama. Catatan rilis menunjukkan commit aset terbaru. Tag yang sudah ada tetap menunjuk ke commit semula.

## Build lokal

Gunakan Flutter 3.50.1. Dari direktori ini jalankan `flutter pub get`, `flutter analyze`, dan `flutter test`. Build iOS membutuhkan macOS dan Xcode. Jalankan `flutter build ios --simulator --debug --no-codesign` untuk menghasilkan `build/ios/iphonesimulator/Runner.app`.

## Distribusi iPhone

Build ini untuk simulator. Untuk TestFlight, daftarkan bundle ID `id.biz.afz.sukauang` pada akun Apple Developer, siapkan signing, buat arsip iOS perangkat, lalu ekspor atau unggah melalui App Store Connect. Sertifikat dan kredensial dimasukkan melalui pengaturan akses GitHub Actions jika distribusi itu diotomasi nanti.

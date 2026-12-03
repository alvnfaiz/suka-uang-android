# Suka Uang untuk Android

Fondasi Flutter dan workflow iOS pada branch ini berada di [flutter/](flutter/README.md).

Aplikasi Android untuk mencatat isi celengan, setoran dan pengambilan, serta progres target tabungan.

## Build lokal

Gunakan JDK 17, Android SDK Platform 35, dan Gradle 8.9. Set `SUKA_UANG_API_URL` ke URL HTTPS dasar API, termasuk path awalan seperti `/api`.

```powershell
$env:SUKA_UANG_API_URL = 'https://example.com/api'
gradle assembleDebug
```

Jalankan dari direktori proyek Android. APK debug tersedia di `app/build/outputs/apk/debug/app-debug.apk`. Build memasukkan nilai environment variable ke `BuildConfig`. Alamat server tetap dapat diketahui dari APK atau trafik aplikasi, sehingga gunakan autentikasi server untuk melindungi data.

## Instalasi

Unduh aset APK dari tab **Releases**. Untuk memasang sebagai pembaruan, paket yang terpasang harus memakai sertifikat penandatanganan yang kompatibel.

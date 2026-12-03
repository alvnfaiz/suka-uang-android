# Suka Uang

Gunakan dokumen ini saat membuat atau meninjau perubahan UI. Utamakan keterbacaan saldo, jumlah pecahan, dan tindakan yang bisa dilakukan pengguna.

## Referensi visual

| Referensi | Penerapan |
| --- | --- |
| Referensi aplikasi Pillar yang diberikan pengguna | Permukaan gelap, satu aksen hijau mint, saldo utama rata kiri, dan ilustrasi kartu yang bertumpuk secara asimetris pada splash. |
| Gaya utilitarian ala Qt yang dijelaskan pengguna | Tindakan jelas, daftar sejajar, jarak konsisten, permukaan datar, dan garis pemisah tipis bila diperlukan. |

## Warna

| Fungsi | Warna |
| --- | --- |
| Latar aplikasi dan splash | `#101919` |
| Panel, dialog, navbar | `#192726` |
| Garis pemisah | `#344440` |
| Kontrol sekunder dan pilihan aktif | `#25403A` |
| Aksen mint untuk aksi, saldo, dan progres | `#99E5BA` |
| Teks utama | `#EDF8F2` |
| Teks sekunder | `#A9C1B8` |
| Peringatan dan tindakan destruktif | `#FFA6AA` pada `#40282D` |

Pakai warna solid. Merah dan biru hanya muncul sebagai aksen singkat pada animasi glitch. Gunakan garis 1 dp jika dua area memerlukan pemisah. Hindari bayangan dan dekorasi berulang.

## Tipografi

- Chakra Petch Bold untuk judul halaman 28 sp, judul bagian 20 sp, dan saldo utama 36 sp. Jika Bank Gothic berlisensi tersedia, gunakan sebagai font judul dan angka utama.
- Sans-serif sistem untuk teks isi 15 sp, teks sekunder 13–14 sp, dan label navbar 11 sp. Gunakan bobot medium untuk tombol dan label data.
- Tampilkan rupiah dengan pemisah ribuan Indonesia. Tekankan nominal dan status melalui ukuran serta bobot. Gunakan kapital normal untuk label.

## Ukuran dan jarak

| Komponen | Ukuran |
| --- | --- |
| Margin horizontal layar | 20 dp |
| Padding panel | 16 dp |
| Jarak umum | 4 dp antarlabel terkait, 8 dp antarkontrol, 12–16 dp antarpanel, 24 dp antarbagian |
| Tombol dan area sentuh ikon | Minimal 48 dp |
| Kolom input | Minimal 52 dp |
| Baris pecahan | Minimal 56 dp |
| Navbar | Lima posisi sama lebar, tinggi item 60 dp, ikon 21 dp, teks rata tengah |
| Radius panel dan tombol | 10 dp |
| Radius panel bawah | 16 dp |

## Komposisi dan interaksi

- Home mengutamakan saldo, diikuti progres gabungan dan rincian target. Sejajarkan label ke kiri dan angka pembanding ke kanan.
- Grafik arus kas memakai data pencatatan pengguna untuk 30 hari dengan pilihan Bersih, Masuk, dan Keluar. Profil memakai aksi teks dengan kelompok dan garis pemisah. Profil anonim hanya menyediakan aksi Simpan ke Cloud.
- Isi Celengan menggunakan satu daftar dengan garis pemisah. Gunakan ikon hanya bila membantu membedakan tindakan atau jenis data.
- Ringkasan Isi Celengan berbentuk kartu kredit datar dengan bidang mint dan teks gelap. Riwayat memakai heading tanggal, nominal yang menonjol, dan satu kartu per sesi.
- Prioritas target mengikuti urutan kartu dari atas ke bawah. Gunakan pegangan geser dengan tindakan aksesibilitas untuk menaikkan atau menurunkan prioritas. Panel Profil dan Analytics memakai permukaan gelap dengan teks terang.
- Kartu Target menggunakan ikon pensil untuk membuka form edit. Hapus target berupa aksi teks di dalam form dan meminta konfirmasi tanpa kata sandi.
- Pilihan aktif memakai warna aksen. Berikan umpan balik sentuhan serta label aksesibilitas untuk kontrol ikon.
- Splash menampilkan ilustrasi kartu. Nama **Suka Uang** digunakan pada launcher, Home, dan layar masuk.
- Pertahankan animasi saldo dan setoran sebagai umpan balik singkat dan hormati pengaturan animasi sistem.
- Gunakan teks tindakan yang langsung, misalnya **Tambah tabungan**, **Ambil uang**, dan **Simpan target**.

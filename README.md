<div align="center">

<img src="docs/brand/shiroka-banner.webp" alt="Shiroka — Schale All-in-One Anime, Manga & Light Novel Hub" width="100%">

<br><br>

**Satu aplikasi Android untuk nonton anime, baca manga &amp; webtoon, dan ikuti light novel — cepat, multi-sumber, tanpa iklan.**

<p>
  <a href="https://github.com/ibnunurbarokah148-wq/Shiroka/releases/latest"><img src="https://img.shields.io/github/v/release/ibnunurbarokah148-wq/Shiroka?style=for-the-badge&label=Download&labelColor=10182A&color=55C8FF&logo=android&logoColor=55C8FF" alt="Download Rilis Terbaru"></a>
  <img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-0B1020?style=for-the-badge&labelColor=10182A&color=55C8FF&logo=android&logoColor=55C8FF" alt="Android 7.0+">
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-0B1020?style=for-the-badge&labelColor=10182A&color=80E5FF&logo=kotlin&logoColor=80E5FF" alt="Kotlin Jetpack Compose">
  <img src="https://img.shields.io/badge/Multi--Scraper-13%20Sumber%20Aktif-0B1020?style=for-the-badge&labelColor=10182A&color=63DDAA" alt="13 Sumber Aktif">
  <a href="./LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-0B1020?style=for-the-badge&labelColor=10182A&color=55C8FF" alt="Lisensi GPL-3.0"></a>
</p>

<p>
  <a href="https://github.com/ibnunurbarokah148-wq/Shiroka/stargazers"><img src="https://img.shields.io/github/stars/ibnunurbarokah148-wq/Shiroka?style=flat-square&labelColor=10182A&color=55C8FF" alt="GitHub Stars"></a>
  <a href="https://github.com/ibnunurbarokah148-wq/Shiroka/issues"><img src="https://img.shields.io/github/issues/ibnunurbarokah148-wq/Shiroka?style=flat-square&labelColor=10182A&color=80E5FF" alt="GitHub Issues"></a>
  <img src="https://img.shields.io/badge/UI-Dark%20Cyan%20Schale-0B1020?style=flat-square&labelColor=10182A&color=1B2942" alt="Dark Cyan UI">
</p>

[**Download APK**](https://github.com/ibnunurbarokah148-wq/Shiroka/releases/latest) &nbsp;·&nbsp; [**Laporkan Bug**](https://github.com/ibnunurbarokah148-wq/Shiroka/issues)

<p>
  <a href="#keunggulan">Keunggulan</a> &nbsp;·&nbsp;
  <a href="#tampilan">Tampilan</a> &nbsp;·&nbsp;
  <a href="#sumber-multi-scraper">Sumber Multi-Scraper</a> &nbsp;·&nbsp;
  <a href="#fitur">Fitur</a> &nbsp;·&nbsp;
  <a href="#instalasi--build">Instalasi &amp; Build</a> &nbsp;·&nbsp;
  <a href="#lisensi">Lisensi</a>
</p>

</div>

---

## Keunggulan

**Shiroka** menyatukan **4 sumber Anime**, **7 sumber Manga/Webtoon**, dan **2 sumber Light Novel** dalam satu antarmuka **Dark Cyan Schale** yang responsif dan bersih:

- **3-in-1 Media Hub** — Nonton anime & donghua HD, baca manga/manhwa/manhua maupun LINE Webtoon, hingga baca Light Novel berbahasa Indonesia tanpa perlu pindah aplikasi.
- **Unified Deduplication &amp; Multi-Source Switcher** — Judul yang muncul di beberapa penyedia otomatis digabung agar katalog tidak duplikat, lalu kamu tetap bebas berpindah antar sumber langsung di halaman detail sesuai kualitas atau kelengkapan bab.
- **Antarmuka Dark Cyan Schale** — Desain khusus berpalet biru gelap & cyan dengan *Floating Glassmorphic Bottom Dock*, *Bento Media Hub* di Beranda, *Illuminated Segmented Media Bar*, mode Grid/List di Koleksi, dan kartu profil **Sensei ID**.
- **Offline-First &amp; Lokal Sepenuhnya** — Tanpa login, tanpa akun cloud, dan 0 iklan. Seluruh riwayat, progres baca, dan preferensi tersimpan lokal dengan dukungan *cache-first*, backup JSON, dan transfer QR antar perangkat.

## Tampilan

<table>
  <tr>
    <td align="center" width="33.3%"><img src="docs/screenshots/home.webp" width="220" alt="Beranda Shiroka dengan Bento Media Hub dan Hero Showcase"><br><sub><b>Beranda</b><br>Hero Showcase &amp; Bento Media Hub</sub></td>
    <td align="center" width="33.3%"><img src="docs/screenshots/explore.webp" width="220" alt="Halaman Jelajah Multi-Sumber di Shiroka"><br><sub><b>Jelajah</b><br>Filter Semua · Anime · Manga · Novel</sub></td>
    <td align="center" width="33.3%"><img src="docs/screenshots/detail.webp" width="220" alt="Halaman Detail Judul di Shiroka"><br><sub><b>Detail</b><br>Info lengkap, genre &amp; pindah sumber</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/library.webp" width="220" alt="Koleksi Anime, Manga, dan Novel di Shiroka"><br><sub><b>Koleksi</b><br>Inline search, Grid/List &amp; Tab Novel</sub></td>
    <td align="center"><img src="docs/screenshots/profile.webp" width="220" alt="Kartu Sensei ID dan Profil di Shiroka"><br><sub><b>Profil Sensei</b><br>Sensei ID, XP, Statistik &amp; 13 Sumber</sub></td>
    <td align="center"><img src="docs/screenshots/settings.webp" width="220" alt="Halaman Pengaturan Dark Cyan Shiroka"><br><sub><b>Pengaturan</b><br>Identity Card &amp; kontrol lengkap</sub></td>
  </tr>
</table>

## Sumber Multi-Scraper

Seluruh katalog disatukan lewat layer abstraksi per media sehingga ketika satu penyedia lambat atau tidak lengkap, penyedia lain tetap siap dipakai:

| Kategori | Sumber | Domain / Endpoint | Cakupan Konten |
| :--- | :--- | :--- | :--- |
| **Anime** | **Server Utama** | OtakuDesu / Samehadaku API | Katalog utama, jadwal tayang &amp; streaming |
| **Anime** | **Kuramanime** | `v20.kuramanime.ing` | Scraper anime Indonesia cadangan |
| **Anime** | **Animekompi** | `v11.animekompi.sbs` | API JSON &amp; resolver video cepat |
| **Anime** | **Raja Donghua** | `rajadonghua.com` | Donghua &amp; animasi Tiongkok |
| **Manga** | **Shinigami** | `api.shngm.io` | Manhwa &amp; manga sub Indonesia |
| **Manga** | **Kiryuu** | `v7.kiryuu.to` | Katalog manga/manhwa adaptasi KonMik |
| **Manga** | **Komiku** | `komiku.org` | Arsip manga klasik &amp; populer ID |
| **Manga** | **LINE Webtoon** | `webtoons.com` | Webtoon Originals &amp; Canvas ID/EN |
| **Manga** | **MangaPark** | `mangapark.net` | Katalog &amp; chapter manga bahasa Inggris |
| **Manga** | **MangaKakalot** | `kakamanga` | Katalog &amp; chapter manga bahasa Inggris |
| **Manga** | **Rawkuma** | `rawkuma.net` | Manga raw Jepang |
| **Light Novel** | **RanahNovel** | `ranahnovel.com` | Light novel terjemahan Indonesia |
| **Light Novel** | **Kaori Translation** | `kaoritranslation.blogspot.com` | 340+ judul LN berikut ilustrasi |

## Fitur

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>Pemutar Anime (Media3)</h3>
      <ul>
        <li>Pemutar <b>Media3 ExoPlayer</b> dengan pemilihan resolusi, kecepatan putar, dan mode pas/isi layar.</li>
        <li>Gestur kontrol kecerahan, volume, serta ketuk dua kali untuk lompat cepat.</li>
        <li>Lewati opening (<b>AniSkip</b> / +85 detik), lanjut otomatis ke episode berikutnya, dan <b>Picture-in-Picture</b>.</li>
        <li>Unduh episode tunggal atau rentang episode untuk ditonton offline, dengan opsi khusus Wi-Fi.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Pembaca Manga &amp; Light Novel</h3>
      <ul>
        <li>Reader manga vertikal dengan navigasi antar chapter, mode hemat data, dan lanjut dari halaman terakhir.</li>
        <li>Dukungan terjemahan chapter <i>on-device</i> menggunakan model OCR/terjemahan lokal.</li>
        <li>Pembaca <b>Light Novel</b> khusus lengkap dengan progres bab, ukuran teks, dan ilustrasi bawaan bab.</li>
        <li>Sakelar sumber langsung di halaman detail jika sebuah judul tersedia di lebih dari satu scraper.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Koleksi &amp; Pencarian Pintar</h3>
      <ul>
        <li><b>Koleksi terpadu</b> untuk Anime, Manga, dan Novel dalam satu layar dengan filter pencarian instan.</li>
        <li>Sakelar tampilan <b>Grid / List</b> pada daftar favorit anime plus pengurutan &amp; daftar koleksi kustom.</li>
        <li><b>Jelajah Multi-Sumber</b> dengan pencarian judul, filter media, kategori genre cepat, dan pengurutan.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Profil Sensei &amp; Utilitas</h3>
      <ul>
        <li><b>Sensei ID</b> dengan sistem XP &amp; level, statistik tontonan mingguan, dan lembar inspeksi <b>13 Sumber</b>.</li>
        <li><b>Backup &amp; Restore JSON</b> (<code>shiroka-backup.json</code>, tetap kompatibel dengan cadangan lama) serta transfer via <b>QR Code</b>.</li>
        <li>Pilihan tema Dark Cyan, AMOLED, Terang, atau Material You, serta dukungan 4 bahasa (ID, EN, MS, ZH).</li>
      </ul>
    </td>
  </tr>
</table>

## Instalasi &amp; Build

### Pasang APK di Android

1. Buka halaman [**Rilis Terbaru**](https://github.com/ibnunurbarokah148-wq/Shiroka/releases/latest) dan unduh berkas APK rilis (**Android 7.0 / API 24** atau lebih baru).
2. Buka berkas APK dari pengelola berkas di ponsel dan izinkan instalasi dari sumber tidak dikenal bila diminta.
3. Buka **Shiroka** — seluruh sumber Anime, Manga, dan Light Novel langsung siap dipakai tanpa login.

<details>
<summary><b>Build &amp; Uji dari Source (Gradle)</b></summary>

<br>

Pastikan lingkungan pengembangan sudah menyiapkan **JDK 17+**, **Android SDK (compileSdk 37 / targetSdk 37, minSdk 24)**, dan `ANDROID_HOME` aktif.

```powershell
# 0. Clone repositori
git clone https://github.com/ibnunurbarokah148-wq/Shiroka.git
cd Shiroka

# 1. Jalankan seluruh unit test
.\gradlew.bat testDebugUnitTest --no-configuration-cache --no-daemon

# 2. Build APK release universal (dengan R8 & baseline profile)
.\gradlew.bat assembleRelease -PabiSplits=false --no-configuration-cache --no-daemon
```

Output build berada di:
- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release (`applicationId = "com.shiroka.app"`): `app/build/outputs/apk/release/app-release.apk`

#### Ringkasan Teknologi &amp; Struktur Modul

Kotlin &amp; Jetpack Compose (Material 3) · Media3 ExoPlayer · Room &amp; DataStore · WorkManager · OkHttp, Retrofit &amp; Moshi · Coil 3 · Haze.

```text
app/src/main/java/com/fuwanime
├── data/
│   ├── remote/       # Scraper & API anime (OtakuDesu/Samehadaku, Kuramanime, Animekompi, Raja Donghua)
│   ├── manga/        # Scraper multi-sumber manga ID/EN/RAW, LINE Webtoon, & penggabungan chapter
│   ├── novel/        # Scraper Light Novel (RanahNovel & Kaori Translation)
│   ├── meta/         # Integrasi AniList & AniSkip
│   ├── backup/       # Ekspor/impor shiroka-backup.json
│   └── local/        # Entity Room, DAO, & preferensi DataStore
├── playback/         # Layanan pemutaran Media3, PiP, & kontrol latar
├── ui/
│   ├── components/   # PosterCard, TagChip, SectionHeader & komponen tema Dark Cyan
│   ├── home/         # Beranda Bento Media Hub, Hero Showcase, RankedRow & rak Novel
│   ├── explore/      # Eksplorasi multi-sumber & filter genre cepat
│   ├── library/      # Koleksi terpadu (Anime, Manga, Novel) & toggle Grid/List
│   ├── manga/        # Rak, detail & pembaca vertikal manga
│   ├── novel/        # Detail & pembaca Light Novel
│   ├── profile/      # Kartu Sensei ID, sheet 13 sumber & pintasan profil
│   ├── settings/     # Shiroka Identity Card & pengaturan lengkap
│   └── navigation/   # Floating Glassmorphic Bottom Dock & rute layar
└── util/             # Helper format, lokalisasi & utilitas sistem
```

</details>

## Lisensi

> [!NOTE]
> **Shiroka** adalah aplikasi klien dan **tidak meng-host, menyimpan secara terpusat, atau memiliki file video, gambar manga, maupun teks novel**. Seluruh informasi, aliran video, dan bab bacaan diambil langsung dari penyedia pihak ketiga yang tersedia. Penggunaan aplikasi tunduk pada hukum dan hak cipta yang berlaku di wilayah masing-masing.

- **Privasi &amp; Kepatuhan**: [Kebijakan Privasi](./docs/legal/privacy.md) · [Ketentuan Layanan](./docs/legal/terms.md) · [Audit SDK Pihak Ketiga](./docs/third-party-sdk-audit.md)
- **Lisensi Kode Sumber**: Seluruh kode sumber aplikasi dilisensikan di bawah **[GNU General Public License v3.0](./LICENSE)** (`GPL-3.0-or-later`), berbasis fondasi proyek terbuka GPL-3.0 *FuwaStream* yang kemudian dikembangkan ulang menjadi Shiroka dengan integrasi multi-sumber Anime, Manga, Light Novel, serta desain antarmuka Dark Cyan tersendiri.
- **Merek &amp; Aset**: Nama, logo, banner, dan ikon maskot **Shiroka** tidak termasuk dalam lisensi kode sumber di atas.

<div align="center">

<br>

<img src="docs/brand/shiroka-icon.png" width="60" alt="Ikon Shiroka">

**Shiroka · Dark Cyan Schale Media Hub**

<sub>Anime · Manga &amp; Webtoon · Light Novel — Satu Tempat, Multi-Sumber, Tanpa Iklan.</sub>

<br>

[GitHub](https://github.com/ibnunurbarokah148-wq/Shiroka) &nbsp;·&nbsp; [Releases](https://github.com/ibnunurbarokah148-wq/Shiroka/releases) &nbsp;·&nbsp; [Issues](https://github.com/ibnunurbarokah148-wq/Shiroka/issues)

</div>

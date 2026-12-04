# Kebijakan Privasi Shiroka

Terakhir diperbarui: 4 Desember 2026

## Ringkasan

Shiroka tidak memiliki akun, server pengembang, iklan, maupun pelacak. Semua data yang kamu buat di aplikasi ini disimpan secara lokal di perangkatmu sendiri dan tidak pernah dikirim ke pengembang.

## Data yang disimpan di perangkat

- Riwayat tontonan anime beserta posisi dan durasi episode (untuk "Lanjutkan Nonton").
- Daftar favorit, status koleksi, serta catatan baca manga dan light novel.
- Riwayat pencarian (disimpan lokal di perangkat).
- Pengaturan aplikasi: tema Dark Cyan / Material 3, kualitas video, kualitas unduhan, dan opsi pemutar maupun pembaca.
- File episode atau chapter yang diunduh untuk diakses secara offline.

Data ini tersimpan di database lokal (Room) dan penyimpanan privat aplikasi (DataStore). Tidak ada satu pun yang dikirim ke server pengembang.

## Data yang tidak dikumpulkan

- Tidak ada akun, email, nomor telepon, atau nama pengguna.
- Tidak ada analitik, pelacakan perilaku, iklan, maupun SDK yang memprofilkan pengguna.
- Tidak ada laporan crash otomatis.
- Untuk sumber tertentu yang membutuhkan evaluasi skrip halaman, WebView tersembunyi hanya dipakai seperlunya di perangkat tanpa mengumpulkan atau mengirimkan data pengguna ke pengembang.

## Koneksi ke layanan pihak ketiga

Agar dapat menampilkan katalog, streaming, maupun bacaan, aplikasi terhubung langsung dari perangkat ke penyedia konten pihak ketiga sesuai fitur yang kamu buka:

| Kategori | Layanan / Sumber | Data yang terlihat oleh layanan |
| --- | --- | --- |
| Anime | Server Utama (`OtakuDesu / Samehadaku API`), `v20.kuramanime.ing`, `v11.animekompi.sbs`, `rajadonghua.com` | Alamat IP, User-Agent, permintaan katalog/aliran video |
| Manga & Webtoon | `api.shngm.io`, `v7.kiryuu.to`, `komiku.org`, `webtoons.com`, `mangapark.net`, `kakamanga`, `rawkuma.net` | Alamat IP, User-Agent, permintaan katalog/chapter |
| Light Novel | `ranahnovel.com`, `kaoritranslation.blogspot.com` | Alamat IP, User-Agent, permintaan katalog/bab novel |
| Terjemahan Offline | Model ML Kit (Google) — unduh model sekali pakai | Alamat IP, User-Agent saat mengunduh model |

OCR dan terjemahan berjalan sepenuhnya di perangkat setelah model diunduh; gambar dan teks chapter tidak dikirim ke layanan pengembang mana pun.

Pengembang tidak menerima, menyimpan, atau menjual data tersebut. Penggunaan layanan pihak ketiga tunduk pada kebijakan privasi masing-masing layanan.

## Izin aplikasi

| Izin | Kegunaan | Wajib? |
| --- | --- | --- |
| `INTERNET` | Mengambil katalog, streaming anime, dan membaca manga/novel | Ya |
| `ACCESS_NETWORK_STATE` | Mendeteksi Wi-Fi vs data seluler (kualitas video, aturan unduh) | Ya |
| `POST_NOTIFICATIONS` | Notifikasi rilis baru dan progres unduhan | Tidak (opsional) |

## Cadangan & Transfer Data

- Jika cadangan otomatis Android aktif, data lokal aplikasi dapat ikut dicadangkan oleh layanan cadangan Google sesuai setelan perangkat.
- Kamu juga dapat membuat cadangan JSON (`shiroka-backup.json`) ke folder pilihanmu atau mentransfer koleksi antar perangkat lewat kode QR secara langsung.

## Anak-anak

Aplikasi ditujukan untuk pengguna berusia 13 tahun ke atas. Aplikasi tidak mengumpulkan data pribadi apa pun dari siapa pun, termasuk anak-anak.

## Keamanan

Data tersimpan di penyimpanan privat aplikasi yang dilindungi sandbox Android. Tidak ada transmisi data pribadi ke server pengembang karena server tersebut tidak ada.

## Hak dan penghapusan data

Data dapat dihapus kapan saja di aplikasi melalui menu **Pengaturan → Data → Hapus semua data**. Tindakan ini menghapus favorit, riwayat tontonan/bacaan, riwayat pencarian, pengaturan, dan file unduhan secara permanen. Menghapus aplikasi juga menghapus seluruh datanya.

## Perubahan kebijakan

Perubahan akan dirilis bersama versi baru aplikasi dan tercatat di repositori publik resmi Shiroka:
<https://github.com/ibnunurbarokah148-wq/Shiroka>

## Kontak

`support@shiroka.app`

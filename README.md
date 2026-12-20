# 📚 Aplikasi Daftar Tugas Kuliah (Android + Backend Cloudflare Workers + Database Supabase)

Halo! 👋 Ini project tugas kuliah untuk membuat **aplikasi Android sederhana** yang memakai **database cloud Supabase (PostgreSQL)** dan **backend serverless di Cloudflare Workers**.

Aplikasinya berfungsi untuk mencatat daftar tugas kuliah lengkap dengan **mata kuliah & dosen pengampu**, **status selesai/belum**, serta **catatan tambahan** di tiap tugas. Semua kode (baik Kotlin di Android maupun JavaScript di Cloudflare Workers) sudah dilengkapi **komentar baris demi baris** supaya gampang dipelajari dan dijelaskan waktu presentasi 🙌

🌐 **Link Backend Live (Cloudflare Workers):**  
`https://api-tugas-kuliah.rafli-tugas.workers.dev/` *(bisa dibuka langsung di browser untuk cek status aktif)*

---

## 🏗️ Arsitektur Sistem (Kenapa Pakai Backend Cloudflare Workers?)

Aplikasi ini memakai arsitektur **3 lapis (3-Tier Architecture)** seperti aplikasi modern pada umumnya:

```
┌───────────────────────────┐       HTTPS (JSON)       ┌───────────────────────────┐      REST / HTTPS     ┌───────────────────────────┐
│     Aplikasi Android      │  ─────────────────────►  │    Cloudflare Workers     │  ──────────────────►  │     Database Supabase     │
│ (Kotlin + Jetpack Compose)│  ◄─────────────────────  │  (Serverless Edge API)    │  ◄──────────────────  │   (PostgreSQL - 3 Tabel)  │
└───────────────────────────┘     Retrofit Client      └───────────────────────────┘   Secret Key (Aman)   └───────────────────────────┘
```

**Kenapa nggak tembak database langsung dari HP?**
1. **Keamanan Key:** `SUPABASE_SECRET_KEY` disimpan terenkripsi di *Cloudflare Worker Secrets*, **tidak** ditaruh di kode Android ataupun GitHub. Jadi orang lain nggak bisa membongkar APK untuk mencuri kunci database.
2. **Row Level Security (RLS):** Ketiga tabel di Supabase diaktifkan RLS-nya tanpa akses publik, sehingga data hanya bisa diakses lewat pintu resmi yaitu backend Cloudflare Workers kita.
3. **Validasi Terpusat:** Pengecekan input kosong atau ID tidak valid dilakukan di backend sebelum menyentuh database.

---

## ✨ Fitur Aplikasi

- 📘 **Kelola Mata Kuliah:** Tambah, lihat, dan hapus mata kuliah beserta nama dosennya.
- 📝 **Kelola Tugas Kuliah (Full CRUD):** Tambah tugas baru (pilih mata kuliah lewat *dropdown*), lihat daftar tugas, ubah nama/mata kuliah tugas, dan hapus tugas.
- ✅ **Centang Selesai:** Tandai tugas yang sudah kelar (teks otomatis tercoret).
- 💬 **Catatan per Tugas:** Tambahkan beberapa catatan kecil di bawah tiap tugas (misal *"kumpul di Google Classroom"* atau *"kelompok 3 orang"*), dan hapus catatan kalau sudah nggak perlu.
- 🔎 **Filter & Hitung Otomatis:** Saklar *"Hanya Belum Selesai"* dan penghitung jumlah tugas yang belum dikerjakan.
- 🔄 **Tombol Muat Ulang:** Ambil data terbaru langsung dari cloud Supabase kapan saja.
- 👤 **Simpan Nama Mahasiswa:** Disimpan lokal di HP menggunakan **Jetpack DataStore** karena sifatnya preferensi pribadi pengguna.

---

## 🗄️ Struktur Database Supabase (3 Tabel Berelasi)

Skema SQL lengkapnya ada di file [`backend/supabase/schema.sql`](backend/supabase/schema.sql). Database terdiri dari **3 tabel** yang saling berelasi:

| Nama Tabel | Kolom | Keterangan |
|---|---|---|
| **`mata_kuliah`** | `id` (PK), `nama`, `dosen`, `created_at` | Tabel induk daftar mata kuliah |
| **`tugas`** | `id` (PK), `nama`, `mata_kuliah_id` (FK), `selesai`, `created_at` | Tabel tugas, nyambung ke `mata_kuliah` |
| **`catatan`** | `id` (PK), `tugas_id` (FK), `isi`, `created_at` | Tabel catatan kecil, nyambung ke `tugas` |

> **Keterangan:** **PK** = *Primary Key* (ID unik otomatis naik), **FK** = *Foreign Key* (kunci tamu penghubung antar tabel).

### Relasi Antar Tabel

```
mata_kuliah (1) ──────< (banyak) tugas (1) ──────< (banyak) catatan
```

- **1 Mata Kuliah** bisa punya **banyak Tugas**.
- **1 Tugas** bisa punya **banyak Catatan**.
- Memakai aturan **`ON DELETE CASCADE`**: kalau sebuah mata kuliah dihapus, semua tugas beserta catatan di dalamnya ikut terhapus otomatis oleh PostgreSQL supaya tidak ada data yatim (*orphan data*).

---

## 🔌 Daftar Endpoint Backend (Cloudflare Workers API)

Seluruh routing endpoint diatur di dalam [`backend/src/worker.js`](backend/src/worker.js):

| Method | Endpoint | Fungsi | Contoh Body JSON |
|---|---|---|---|
| `GET` | `/` atau `/api` | Cek apakah backend aktif | - |
| `GET` | `/api/mata-kuliah` | Ambil semua mata kuliah (urut abjad) | - |
| `POST` | `/api/mata-kuliah` | Tambah mata kuliah baru | `{"nama": "Pemrograman Mobile", "dosen": "Pak Budi"}` |
| `DELETE` | `/api/mata-kuliah?id=1` | Hapus mata kuliah berdasarkan ID | - |
| `GET` | `/api/tugas` | Ambil semua tugas + JOIN nama mata kuliah & dosen | - |
| `GET` | `/api/tugas?belum_selesai=true` | Ambil tugas yang belum selesai saja | - |
| `POST` | `/api/tugas` | Tambah tugas baru | `{"nama": "Project Supabase", "mata_kuliah_id": 1}` |
| `PATCH` | `/api/tugas?id=1` | Ubah nama / mata kuliah / status selesai tugas | `{"selesai": true}` |
| `DELETE` | `/api/tugas?id=1` | Hapus tugas berdasarkan ID | - |
| `GET` | `/api/catatan` | Ambil semua catatan tugas | - |
| `POST` | `/api/catatan` | Tambah catatan pada sebuah tugas | `{"tugas_id": 1, "isi": "Kumpulkan link GitHub"}` |
| `DELETE` | `/api/catatan?id=1` | Hapus satu catatan berdasarkan ID | - |

---

## 📁 Struktur Folder Project (Penjelasan Tiap File)

Satu repository ini berisi **2 bagian sekaligus**: aplikasi Android (`app/`) dan backend Cloudflare Workers (`backend/`).

```
aplikasi-sederhana-dengan-menggunakan-database-supabase/
│
├── app/src/main/java/com/example/apliksidatabsesupabase/   # 📱 KODE APLIKASI ANDROID
│   ├── MainActivity.kt              -> Pintu masuk utama aplikasi Android
│   ├── data/
│   │   ├── ApiConfig.kt             -> Tempat menaruh URL backend Cloudflare Workers (BASE_URL)
│   │   ├── ApiService.kt            -> Daftar endpoint REST API (Retrofit Interface)
│   │   ├── RetrofitClient.kt        -> Konfigurasi koneksi HTTP & parser JSON
│   │   ├── Models.kt                -> Data class Kotlin penampung JSON 3 tabel
│   │   ├── TugasRepository.kt       -> Perantara ViewModel dengan API & penanganan error
│   │   └── PengaturanDataStore.kt   -> Penyimpanan lokal nama mahasiswa & saklar filter
│   └── ui/
│       ├── TugasScreen.kt           -> Seluruh tampilan layar (Jetpack Compose)
│       ├── TugasViewModel.kt        -> Otak layar: memproses aksi user ke Repository
│       ├── TugasUiState.kt          -> Kumpulan data state yang sedang tampil di layar
│       ├── TugasEvent.kt            -> Daftar aksi user (klik simpan, centang, hapus, dll)
│       └── theme/                   -> Pengaturan warna (Teal & Amber) dan ukuran font
│
└── backend/                                                # ☁️ KODE BACKEND CLOUDFLARE WORKERS
    ├── src/
    │   └── worker.js                -> Kode utama Serverless API (CRUD 3 tabel + JOIN + CORS)
    ├── supabase/
    │   └── schema.sql               -> Query SQL pembuat 3 tabel + RLS di Supabase
    ├── scripts/
    │   └── tes-live.mjs             -> Skrip tes otomatis seluruh endpoint CRUD secara live
    ├── wrangler.jsonc               -> Konfigurasi Cloudflare Workers (nama, vars, observability)
    ├── .dev.vars.example            -> Contoh file secret untuk testing lokal
    └── package.json                 -> Skrip perintah dev, deploy, dan test
```

---

## 🔄 Alur Kerja Aplikasi (Contoh Saat User Klik "Simpan")

Supaya gampang dijelaskan waktu demo, begini perjalanan datanya dari layar HP sampai tersimpan di cloud:

1. **User** mengisi nama tugas, memilih mata kuliah di *dropdown*, lalu menekan tombol **Simpan** di `TugasScreen.kt`.
2. **UI** mengirim sinyal `TugasEvent.Simpan` ke `TugasViewModel.kt`.
3. **ViewModel** mengecek apakah input sudah terisi, lalu memanggil `repository.tambahTugas(...)` di *background thread* (Coroutines) supaya layar HP tidak *freeze*.
4. **Repository & Retrofit** mengirim HTTP request `POST /api/tugas` berisi JSON ke URL **Cloudflare Workers**.
5. **Cloudflare Worker (`src/worker.js`)** menerima JSON tersebut, memvalidasi isinya, lalu menyisipkan baris baru ke tabel `tugas` di **Supabase** dan mengambil hasilnya beserta data `mata_kuliah` (JOIN).
6. **ViewModel** memanggil `muatUlang()`, memperbarui `TugasUiState`, dan layar **Jetpack Compose** otomatis menampilkan tugas baru tersebut!

---

## 🚀 Cara Menjalankan Aplikasi

Backend dan database project ini **sudah aktif di cloud**, jadi aplikasi Android bisa langsung dijalankan!

1. **Clone** repository ini:
   ```bash
   git clone https://github.com/bdcheater026-hub/aplikasi-sederhana-dengan-menggunakan-database-supabase.git
   ```
2. Buka foldernya di **Android Studio** dan tunggu *Gradle Sync* selesai.
3. Pastikan `BASE_URL` di [`ApiConfig.kt`](app/src/main/java/com/example/apliksidatabsesupabase/data/ApiConfig.kt) mengarah ke `https://api-tugas-kuliah.rafli-tugas.workers.dev/`.
4. Hubungkan HP Android (aktifkan *USB Debugging*) atau nyalakan Emulator, lalu klik tombol ▶️ **Run 'app'**.

> 💡 **Tips saat mencoba aplikasi:** Tambahkan minimal **1 Mata Kuliah** terlebih dahulu, baru tambahkan **Tugas**, karena setiap tugas wajib terhubung ke satu mata kuliah.

### Jika Ingin Deploy Ulang Backend Sendiri
1. Jalankan query [`backend/supabase/schema.sql`](backend/supabase/schema.sql) di **SQL Editor** Supabase.
2. Masuk ke folder `backend`, install dependensi, simpan secret key, lalu deploy:
   ```bash
   cd backend
   npm install
   npx wrangler secret put SUPABASE_SECRET_KEY
   npx wrangler deploy
   ```

---

## 🛠️ Teknologi yang Digunakan

- **Android (Frontend):** Kotlin, Jetpack Compose (Material 3), ViewModel & StateFlow, Coroutines, Retrofit 2 + OkHttp + Kotlinx Serialization, Jetpack DataStore.
- **Backend:** **Cloudflare Workers** (JavaScript ES Module Serverless API, Web Fetch API, Workers Logs & Traces).
- **Database:** **Supabase** (Managed PostgreSQL) dengan 3 tabel berelasi + Row Level Security (RLS).

---

## ✅ Kesesuaian dengan Ketentuan Tugas

| Ketentuan Dosen | Implementasi di Project Ini |
|---|---|
| Aplikasi Android sederhana | ✅ Aplikasi Daftar Tugas Kuliah (Jetpack Compose) |
| Menggunakan database Supabase | ✅ PostgreSQL di Supabase (3 tabel berelasi: `mata_kuliah`, `tugas`, `catatan`) |
| Backend menggunakan Vercel / Cloudflare | ✅ Serverless REST API di **Cloudflare Workers** (`backend/src/worker.js`) |
| Komentar kode & README jelas | ✅ Semua file Kotlin & JS dikomentari lengkap + README penjelasan menyeluruh |

---

## 👨‍💻 Pembuat

**Rafli Achmad Nalisga**  
Project ini dibuat untuk memenuhi tugas kuliah pembuatan aplikasi Android dengan database **Supabase** dan backend **Cloudflare Workers**. Terima kasih sudah mampir! ⭐

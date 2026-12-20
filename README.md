# 📚 Aplikasi Daftar Tugas Kuliah (Android + Backend Vercel + Database Supabase)

Halo! 👋 Ini project tugas kuliah untuk membuat **aplikasi Android sederhana** yang memakai **database cloud Supabase (PostgreSQL)** dan **backend serverless di Vercel**.

Aplikasinya berfungsi untuk mencatat daftar tugas kuliah lengkap dengan **mata kuliah & dosen pengampu**, **status selesai/belum**, serta **catatan tambahan** di tiap tugas. Semua kode (baik Kotlin di Android maupun Node.js di backend Vercel) sudah dilengkapi **komentar baris demi baris** supaya gampang dipelajari dan dijelaskan waktu presentasi 🙌

---

## 🏗️ Arsitektur Sistem (Kenapa Pakai Backend Vercel?)

Aplikasi ini memakai arsitektur **3 lapis (3-Tier Architecture)** seperti aplikasi modern pada umumnya:

```
┌───────────────────────────┐       HTTPS (JSON)       ┌───────────────────────────┐     Supabase SDK      ┌───────────────────────────┐
│     Aplikasi Android      │  ─────────────────────►  │      Backend Vercel       │  ──────────────────►  │     Database Supabase     │
│ (Kotlin + Jetpack Compose)│  ◄─────────────────────  │  (Node.js Serverless API) │  ◄──────────────────  │   (PostgreSQL - 3 Tabel)  │
└───────────────────────────┘     Retrofit Client      └───────────────────────────┘   Secret Key (Aman)   └───────────────────────────┘
```

**Kenapa nggak tembak database langsung dari HP?**
1. **Keamanan Key:** `SUPABASE_SECRET_KEY` disimpan aman di *Environment Variables* Vercel, **tidak** ditaruh di kode Android ataupun GitHub. Jadi orang lain nggak bisa membongkar APK untuk mencuri kunci database.
2. **Row Level Security (RLS):** Ketiga tabel di Supabase diaktifkan RLS-nya tanpa akses publik, sehingga data hanya bisa diakses lewat pintu resmi yaitu backend Vercel kita.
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

## 🔌 Daftar Endpoint Backend (Vercel API)

Di Vercel, setiap file di dalam folder `backend/api/` otomatis menjadi satu endpoint *Serverless Function*:

| Method | Endpoint | Fungsi | Contoh Body JSON |
|---|---|---|---|
| `GET` | `/api` | Cek apakah backend aktif | - |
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

Satu repository ini berisi **2 bagian sekaligus**: aplikasi Android (`app/`) dan backend Vercel (`backend/`).

```
aplikasi-sederhana-dengan-menggunakan-database-supabase/
│
├── app/src/main/java/com/example/apliksidatabsesupabase/   # 📱 KODE APLIKASI ANDROID
│   ├── MainActivity.kt              -> Pintu masuk utama aplikasi Android
│   ├── data/
│   │   ├── ApiConfig.kt             -> Tempat menaruh URL backend Vercel (BASE_URL)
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
└── backend/                                                # ☁️ KODE BACKEND VERCEL
    ├── api/
    │   ├── index.js                 -> Endpoint cek status (/api)
    │   ├── mata-kuliah.js           -> Endpoint CRUD tabel mata_kuliah
    │   ├── tugas.js                 -> Endpoint CRUD + JOIN tabel tugas
    │   └── catatan.js               -> Endpoint CRUD tabel catatan
    ├── lib/
    │   ├── supabase.js              -> Pembuat koneksi ke Supabase pakai Env Variable
    │   └── helper.js                -> Fungsi bantu CORS, validasi teks, dan format JSON
    ├── supabase/
    │   └── schema.sql               -> Query SQL pembuat 3 tabel + RLS di Supabase
    ├── scripts/
    │   └── tes-lokal.js             -> Skrip tes otomatis seluruh endpoint CRUD
    ├── vercel.json                  -> Pengaturan routing halaman utama Vercel
    ├── .env.example                 -> Contoh variabel environment yang wajib diisi
    └── package.json                 -> Daftar dependensi Node.js (@supabase/supabase-js)
```

---

## 🔄 Alur Kerja Aplikasi (Contoh Saat User Klik "Simpan")

Supaya gampang dijelaskan waktu demo, begini perjalanan datanya dari layar HP sampai tersimpan di cloud:

1. **User** mengisi nama tugas, memilih mata kuliah di *dropdown*, lalu menekan tombol **Simpan** di `TugasScreen.kt`.
2. **UI** mengirim sinyal `TugasEvent.Simpan` ke `TugasViewModel.kt`.
3. **ViewModel** mengecek apakah input sudah terisi, lalu memanggil `repository.tambahTugas(...)` di *background thread* (Coroutines) supaya layar HP tidak *freeze*.
4. **Repository & Retrofit** mengirim HTTP request `POST /api/tugas` berisi JSON ke server **Vercel**.
5. **Backend Vercel (`api/tugas.js`)** menerima JSON tersebut, memvalidasi isinya, lalu menyisipkan baris baru ke tabel `tugas` di **Supabase** dan mengambil hasilnya beserta data `mata_kuliah` (JOIN).
6. **ViewModel** memanggil `muatUlang()`, memperbarui `TugasUiState`, dan layar **Jetpack Compose** otomatis menampilkan tugas baru tersebut!

---

## 🚀 Cara Setup & Menjalankan dari Nol

### 1. Siapkan Tabel di Supabase
1. Buka dashboard [Supabase](https://supabase.com/dashboard) dan pilih project kamu.
2. Masuk ke menu **SQL Editor** → klik **New query**.
3. Copy-paste seluruh isi file [`backend/supabase/schema.sql`](backend/supabase/schema.sql), lalu klik **Run** (jika tabel sudah dibuat, langkah ini bisa dilewati).

### 2. Deploy Backend ke Vercel
1. Buka [vercel.com](https://vercel.com), login dengan akun GitHub, lalu klik **Add New... → Project**.
2. Pilih repository GitHub ini lalu klik **Import**.
3. Pada bagian **Root Directory**, klik **Edit** → pilih folder **`backend`** → klik **Continue**.
4. Buka bagian **Environment Variables**, lalu tambahkan **2 variabel** berikut:
   - `SUPABASE_URL` = URL project Supabase kamu (contoh: `https://xxxx.supabase.co`)
   - `SUPABASE_SECRET_KEY` = Secret key Supabase kamu (format `sb_secret_...`)
5. Klik **Deploy** dan tunggu sekitar 30 detik sampai selesai.
6. Salin domain Vercel yang didapat (contoh: `https://nama-project-kamu.vercel.app/`). Kalau dibuka di browser, akan muncul tulisan `"Backend Aplikasi Tugas Kuliah (Vercel + Supabase) aktif"`.

### 3. Jalankan Aplikasi di Android Studio
1. Buka folder project ini di **Android Studio** dan tunggu *Gradle Sync* selesai.
2. Buka file [`ApiConfig.kt`](app/src/main/java/com/example/apliksidatabsesupabase/data/ApiConfig.kt), lalu ganti `BASE_URL` dengan link Vercel kamu (pastikan diakhiri garis miring `/`):
   ```kotlin
   object ApiConfig {
       const val BASE_URL = "https://nama-project-kamu.vercel.app/"
   }
   ```
3. Hubungkan HP Android (aktifkan *USB Debugging*) atau nyalakan Emulator, lalu tekan tombol ▶️ **Run 'app'**.

> 💡 **Tips saat pertama mencoba aplikasi:** Tambahkan minimal **1 Mata Kuliah** terlebih dahulu, baru tambahkan **Tugas**, karena setiap tugas wajib terhubung ke satu mata kuliah.

---

## 🛠️ Teknologi yang Digunakan

- **Android (Frontend):** Kotlin, Jetpack Compose (Material 3), ViewModel & StateFlow, Coroutines, Retrofit 2 + OkHttp + Kotlinx Serialization, Jetpack DataStore.
- **Backend:** Node.js Serverless Functions di **Vercel**, `@supabase/supabase-js`.
- **Database:** **Supabase** (Managed PostgreSQL) dengan 3 tabel berelasi + Row Level Security (RLS).

---

## ✅ Kesesuaian dengan Ketentuan Tugas

| Ketentuan Dosen | Implementasi di Project Ini |
|---|---|
| Aplikasi Android sederhana | ✅ Aplikasi Daftar Tugas Kuliah (Jetpack Compose) |
| Menggunakan database Supabase | ✅ PostgreSQL di Supabase (3 tabel berelasi: `mata_kuliah`, `tugas`, `catatan`) |
| Backend menggunakan Vercel / Cloudflare | ✅ Serverless REST API di **Vercel** (`backend/api/*`) |
| Komentar kode & README jelas | ✅ Semua file Kotlin & JS dikomentari lengkap + README penjelasan menyeluruh |

---

## 👨‍💻 Pembuat

**Rafli Achmad Nalisga**  
Project ini dibuat untuk memenuhi tugas kuliah pembuatan aplikasi Android dengan database **Supabase** dan backend **Vercel**. Terima kasih sudah mampir! ⭐

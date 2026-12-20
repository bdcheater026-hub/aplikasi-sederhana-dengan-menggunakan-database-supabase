// =====================================================================
// src/worker.js
// Backend Serverless di CLOUDFLARE WORKERS untuk Aplikasi Daftar Tugas Kuliah.
//
// Tugas Worker ini menjadi jembatan aman antara Aplikasi Android dan Supabase:
//   Aplikasi Android  <---(HTTPS JSON)--->  Cloudflare Worker  <--->  Database Supabase
//
// Daftar Endpoint yang disediakan:
//   GET    / atau /api              -> Cek status backend aktif
//   GET    /api/mata-kuliah         -> Ambil semua mata kuliah
//   POST   /api/mata-kuliah         -> Tambah mata kuliah baru
//   DELETE /api/mata-kuliah?id=1    -> Hapus mata kuliah (tugas & catatan ikut terhapus / CASCADE)
//   GET    /api/tugas               -> Ambil semua tugas + JOIN nama mata kuliah & dosen
//   GET    /api/tugas?belum_selesai=true -> Ambil tugas yang belum selesai saja
//   POST   /api/tugas               -> Tambah tugas baru
//   PATCH  /api/tugas?id=1          -> Ubah nama / mata kuliah / status selesai tugas
//   DELETE /api/tugas?id=1          -> Hapus tugas
//   GET    /api/catatan             -> Ambil semua catatan tugas
//   POST   /api/catatan             -> Tambah catatan baru pada tugas
//   DELETE /api/catatan?id=1        -> Hapus satu catatan
// =====================================================================

// Header CORS supaya API bisa dipanggil dari aplikasi Android maupun browser
const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, PATCH, DELETE, OPTIONS",
  "Access-Control-Allow-Headers": "Content-Type",
};

// Fungsi bantu untuk mengirim response JSON sukses
function kirimJson(data, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      ...CORS_HEADERS,
    },
  });
}

// Fungsi bantu untuk mengirim response JSON error: { "error": "pesan" }
function kirimError(status, pesan) {
  return kirimJson({ error: pesan }, status);
}

// Validasi teks wajib diisi (tidak boleh kosong / cuma spasi)
function teksWajib(nilai) {
  if (typeof nilai !== "string") return null;
  const hasil = nilai.trim();
  return hasil.length > 0 ? hasil : null;
}

// Ambil parameter ?id=... dari URL dan pastikan berupa angka bulat positif
function ambilId(url) {
  const nilai = Number(url.searchParams.get("id"));
  return Number.isInteger(nilai) && nilai > 0 ? nilai : null;
}

// Baca body JSON dari request dengan aman (dibatasi maksimal 64 KB)
async function bacaBodyJson(request) {
  const panjang = Number(request.headers.get("content-length") || "0");
  if (panjang > 65536) {
    throw new Error("Ukuran body request terlalu besar");
  }
  try {
    return await request.json();
  } catch {
    return {};
  }
}

/**
 * Fungsi bantu untuk memanggil REST API bawaan Supabase (PostgREST).
 * Menggunakan SUPABASE_URL dan SUPABASE_SECRET_KEY dari environment Cloudflare.
 */
async function panggilSupabase(env, pathDanQuery, { method = "GET", body, kembalikanData = false } = {}) {
  if (!env.SUPABASE_URL || !env.SUPABASE_SECRET_KEY) {
    throw new Error("SUPABASE_URL atau SUPABASE_SECRET_KEY belum diatur di Cloudflare Worker");
  }

  const headers = {
    apikey: env.SUPABASE_SECRET_KEY,
    Authorization: `Bearer ${env.SUPABASE_SECRET_KEY}`,
  };

  if (body !== undefined) {
    headers["Content-Type"] = "application/json";
  }
  if (kembalikanData) {
    // Minta Supabase mengembalikan baris data yang baru ditambah / diubah
    headers["Prefer"] = "return=representation";
  }

  const res = await fetch(`${env.SUPABASE_URL}/rest/v1/${pathDanQuery}`, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (!res.ok) {
    // Baca pesan error dari Supabase jika gagal
    let detail = `Supabase HTTP ${res.status}`;
    try {
      const errJson = await res.json();
      if (errJson && errJson.message) detail = errJson.message;
    } catch {
      // abaikan bila bukan JSON
    }
    throw new Error(detail);
  }

  // Kalau DELETE tanpa minta data kembali (HTTP 204), langsung selesai
  if (res.status === 204 || !kembalikanData && method === "DELETE") {
    return null;
  }

  return await res.json();
}

// =====================================================================
// Handler Utama Cloudflare Worker (dipanggil setiap ada HTTP request masuk)
// =====================================================================
export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const method = request.method;
    // Rapikan path: buang garis miring di paling belakang (kecuali "/")
    const path = url.pathname.length > 1 ? url.pathname.replace(/\/+$/, "") : url.pathname;

    // Log terstruktur (JSON) agar mudah dicari di menu Logs Cloudflare
    console.log(JSON.stringify({ message: "incoming_request", method, path }));

    // Tangani preflight CORS dari browser
    if (method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    try {
      // ==================== 0. CEK STATUS BACKEND ====================
      if ((path === "/" || path === "/api") && method === "GET") {
        return kirimJson({
          pesan: "Backend Aplikasi Tugas Kuliah (Cloudflare Workers + Supabase) aktif",
          endpoint: ["/api/mata-kuliah", "/api/tugas", "/api/catatan"],
        });
      }

      // ==================== 1. TABEL `mata_kuliah` ====================
      if (path === "/api/mata-kuliah") {
        // READ: Ambil semua mata kuliah urut abjad
        if (method === "GET") {
          const data = await panggilSupabase(env, "mata_kuliah?select=*&order=nama.asc");
          return kirimJson(data);
        }

        // CREATE: Tambah mata kuliah baru
        if (method === "POST") {
          const body = await bacaBodyJson(request);
          const nama = teksWajib(body.nama);
          const dosen = teksWajib(body.dosen);
          if (!nama || !dosen) {
            return kirimError(400, "Nama mata kuliah dan dosen wajib diisi");
          }
          const hasil = await panggilSupabase(env, "mata_kuliah?select=*", {
            method: "POST",
            body: { nama, dosen },
            kembalikanData: true,
          });
          // Supabase mengembalikan array 1 elemen, kita ambil elemen pertamanya
          return kirimJson( hasil[0], 201 );
        }

        // DELETE: Hapus mata kuliah berdasarkan ?id=...
        if (method === "DELETE") {
          const id = ambilId(url);
          if (!id) return kirimError(400, "Parameter id wajib berupa angka");
          await panggilSupabase(env, `mata_kuliah?id=eq.${id}`, { method: "DELETE" });
          return kirimJson({ sukses: true });
        }

        return kirimError(405, "Method tidak didukung");
      }

      // ==================== 2. TABEL `tugas` ====================
      if (path === "/api/tugas") {
        // Query select dengan JOIN otomatis ke tabel mata_kuliah lewat foreign key
        const selectJoin = "select=*,mata_kuliah(nama,dosen)";

        // READ: Ambil daftar tugas (bisa difilter ?belum_selesai=true)
        if (method === "GET") {
          let query = `tugas?${selectJoin}&order=id.desc`;
          if (url.searchParams.get("belum_selesai") === "true") {
            query += "&selesai=eq.false";
          }
          const data = await panggilSupabase(env, query);
          return kirimJson(data);
        }

        // CREATE: Tambah tugas baru
        if (method === "POST") {
          const body = await bacaBodyJson(request);
          const nama = teksWajib(body.nama);
          const mataKuliahId = Number(body.mata_kuliah_id);
          if (!nama) return kirimError(400, "Nama tugas wajib diisi");
          if (!Number.isInteger(mataKuliahId) || mataKuliahId <= 0) {
            return kirimError(400, "mata_kuliah_id wajib diisi");
          }
          const hasil = await panggilSupabase(env, `tugas?${selectJoin}`, {
            method: "POST",
            body: { nama, mata_kuliah_id: mataKuliahId },
            kembalikanData: true,
          });
          return kirimJson(hasil[0], 201);
        }

        // UPDATE: Ubah nama tugas, mata kuliah, atau status selesai
        if (method === "PATCH") {
          const id = ambilId(url);
          if (!id) return kirimError(400, "Parameter id wajib berupa angka");

          const body = await bacaBodyJson(request);
          const perubahan = {};

          if (body.nama !== undefined && body.nama !== null) {
            const nama = teksWajib(body.nama);
            if (!nama) return kirimError(400, "Nama tugas tidak boleh kosong");
            perubahan.nama = nama;
          }
          if (body.mata_kuliah_id !== undefined && body.mata_kuliah_id !== null) {
            const mkId = Number(body.mata_kuliah_id);
            if (!Number.isInteger(mkId) || mkId <= 0) {
              return kirimError(400, "mata_kuliah_id tidak valid");
            }
            perubahan.mata_kuliah_id = mkId;
          }
          if (body.selesai !== undefined && body.selesai !== null) {
            perubahan.selesai = Boolean(body.selesai);
          }

          if (Object.keys(perubahan).length === 0) {
            return kirimError(400, "Tidak ada data yang diubah");
          }

          const hasil = await panggilSupabase(env, `tugas?id=eq.${id}&${selectJoin}`, {
            method: "PATCH",
            body: perubahan,
            kembalikanData: true,
          });
          if (!hasil || hasil.length === 0) {
            return kirimError(404, "Tugas tidak ditemukan");
          }
          return kirimJson(hasil[0]);
        }

        // DELETE: Hapus tugas berdasarkan ?id=...
        if (method === "DELETE") {
          const id = ambilId(url);
          if (!id) return kirimError(400, "Parameter id wajib berupa angka");
          await panggilSupabase(env, `tugas?id=eq.${id}`, { method: "DELETE" });
          return kirimJson({ sukses: true });
        }

        return kirimError(405, "Method tidak didukung");
      }

      // ==================== 3. TABEL `catatan` ====================
      if (path === "/api/catatan") {
        // READ: Ambil semua catatan
        if (method === "GET") {
          const data = await panggilSupabase(env, "catatan?select=*&order=id.desc");
          return kirimJson(data);
        }

        // CREATE: Tambah catatan baru pada sebuah tugas
        if (method === "POST") {
          const body = await bacaBodyJson(request);
          const isi = teksWajib(body.isi);
          const tugasId = Number(body.tugas_id);
          if (!isi) return kirimError(400, "Isi catatan wajib diisi");
          if (!Number.isInteger(tugasId) || tugasId <= 0) {
            return kirimError(400, "tugas_id wajib diisi");
          }
          const hasil = await panggilSupabase(env, "catatan?select=*", {
            method: "POST",
            body: { tugas_id: tugasId, isi },
            kembalikanData: true,
          });
          return kirimJson(hasil[0], 201);
        }

        // DELETE: Hapus satu catatan berdasarkan ?id=...
        if (method === "DELETE") {
          const id = ambilId(url);
          if (!id) return kirimError(400, "Parameter id wajib berupa angka");
          await panggilSupabase(env, `catatan?id=eq.${id}`, { method: "DELETE" });
          return kirimJson({ sukses: true });
        }

        return kirimError(405, "Method tidak didukung");
      }

      // Kalau URL tidak cocok dengan endpoint mana pun
      return kirimError(404, "Endpoint tidak ditemukan");
    } catch (e) {
      const pesan = e instanceof Error ? e.message : String(e);
      console.error(JSON.stringify({ message: "request_failed", method, path, error: pesan }));
      return kirimError(500, pesan || "Terjadi kesalahan di server");
    }
  },
};

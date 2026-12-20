// =====================================================================
// api/tugas.js   ->   endpoint:  /api/tugas
//
//  GET     /api/tugas                     ambil semua tugas (sudah digabung dengan data mata kuliah / JOIN)
//  GET     /api/tugas?belum_selesai=true  ambil hanya tugas yang belum selesai (filter)
//  POST    /api/tugas                     tambah tugas  body: { "nama": "...", "mata_kuliah_id": 1 }
//  PATCH   /api/tugas?id=1                ubah tugas    body: { "nama"?, "mata_kuliah_id"?, "selesai"? }
//  DELETE  /api/tugas?id=1                hapus tugas (catatannya ikut terhapus / CASCADE)
// =====================================================================
const supabase = require("../lib/supabase");
const { setCors, ok, gagal, ambilBody, ambilId, teksWajib } = require("../lib/helper");

module.exports = async function handler(req, res) {
  setCors(res);
  if (req.method === "OPTIONS") return res.status(204).end();

  try {
    // ---------- READ ----------
    if (req.method === "GET") {
      // select("*, mata_kuliah(nama, dosen)") = JOIN otomatis ke tabel mata_kuliah
      // lewat foreign key. Hasilnya tiap tugas punya field "mata_kuliah": { nama, dosen }
      let query = supabase
        .from("tugas")
        .select("*, mata_kuliah(nama, dosen)")
        .order("id", { ascending: false }); // yang terbaru di atas

      // Filter: kalau ada ?belum_selesai=true, cuma ambil yang selesai = false
      if (req.query && req.query.belum_selesai === "true") {
        query = query.eq("selesai", false);
      }

      const { data, error } = await query;
      if (error) throw error;
      return ok(res, data);
    }

    // ---------- CREATE ----------
    if (req.method === "POST") {
      const body = ambilBody(req);
      const nama = teksWajib(body.nama);
      const mataKuliahId = Number(body.mata_kuliah_id);
      if (!nama) return gagal(res, 400, "Nama tugas wajib diisi");
      if (!Number.isInteger(mataKuliahId) || mataKuliahId <= 0) {
        return gagal(res, 400, "mata_kuliah_id wajib diisi");
      }

      const { data, error } = await supabase
        .from("tugas")
        .insert({ nama, mata_kuliah_id: mataKuliahId })
        .select("*, mata_kuliah(nama, dosen)")
        .single();
      if (error) throw error;
      return ok(res, data, 201);
    }

    // ---------- UPDATE ----------
    if (req.method === "PATCH") {
      const id = ambilId(req);
      if (!id) return gagal(res, 400, "Parameter id wajib berupa angka");

      const body = ambilBody(req);
      const perubahan = {}; // hanya kolom yang dikirim yang diubah

      if (body.nama !== undefined && body.nama !== null) {
        const nama = teksWajib(body.nama);
        if (!nama) return gagal(res, 400, "Nama tugas tidak boleh kosong");
        perubahan.nama = nama;
      }
      if (body.mata_kuliah_id !== undefined && body.mata_kuliah_id !== null) {
        const mkId = Number(body.mata_kuliah_id);
        if (!Number.isInteger(mkId) || mkId <= 0) {
          return gagal(res, 400, "mata_kuliah_id tidak valid");
        }
        perubahan.mata_kuliah_id = mkId;
      }
      if (body.selesai !== undefined && body.selesai !== null) {
        perubahan.selesai = Boolean(body.selesai);
      }

      if (Object.keys(perubahan).length === 0) return gagal(res, 400, "Tidak ada data yang diubah");

      const { data, error } = await supabase
        .from("tugas")
        .update(perubahan)
        .eq("id", id)
        .select("*, mata_kuliah(nama, dosen)")
        .single();
      if (error) throw error;
      return ok(res, data);
    }

    // ---------- DELETE ----------
    if (req.method === "DELETE") {
      const id = ambilId(req);
      if (!id) return gagal(res, 400, "Parameter id wajib berupa angka");

      const { error } = await supabase.from("tugas").delete().eq("id", id);
      if (error) throw error;
      return ok(res, { sukses: true });
    }

    return gagal(res, 405, "Method tidak didukung");
  } catch (e) {
    return gagal(res, 500, e.message || "Terjadi kesalahan di server");
  }
};

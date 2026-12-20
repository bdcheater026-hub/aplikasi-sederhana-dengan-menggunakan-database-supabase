// =====================================================================
// api/mata-kuliah.js   ->   endpoint:  /api/mata-kuliah
//
//  GET     /api/mata-kuliah         ambil semua mata kuliah
//  POST    /api/mata-kuliah         tambah mata kuliah   body: { "nama": "...", "dosen": "..." }
//  DELETE  /api/mata-kuliah?id=1    hapus mata kuliah (tugas & catatannya ikut terhapus / CASCADE)
//
// Di Vercel, setiap file di folder /api otomatis jadi 1 endpoint (Serverless Function).
// =====================================================================
const supabase = require("../lib/supabase");
const { setCors, ok, gagal, ambilBody, ambilId, teksWajib } = require("../lib/helper");

module.exports = async function handler(req, res) {
  setCors(res);
  // Browser kadang kirim "OPTIONS" dulu (preflight), cukup dijawab OK
  if (req.method === "OPTIONS") return res.status(204).end();

  try {
    // ---------- READ: ambil semua data ----------
    if (req.method === "GET") {
      const { data, error } = await supabase
        .from("mata_kuliah")
        .select("*")
        .order("nama", { ascending: true }); // urut abjad
      if (error) throw error;
      return ok(res, data);
    }

    // ---------- CREATE: tambah data ----------
    if (req.method === "POST") {
      const body = ambilBody(req);
      const nama = teksWajib(body.nama);
      const dosen = teksWajib(body.dosen);
      if (!nama || !dosen) return gagal(res, 400, "Nama mata kuliah dan dosen wajib diisi");

      const { data, error } = await supabase
        .from("mata_kuliah")
        .insert({ nama, dosen })
        .select()
        .single(); // minta data yang baru dibuat dikembalikan (termasuk id-nya)
      if (error) throw error;
      return ok(res, data, 201);
    }

    // ---------- DELETE: hapus data ----------
    if (req.method === "DELETE") {
      const id = ambilId(req);
      if (!id) return gagal(res, 400, "Parameter id wajib berupa angka");

      const { error } = await supabase.from("mata_kuliah").delete().eq("id", id);
      if (error) throw error;
      return ok(res, { sukses: true });
    }

    return gagal(res, 405, "Method tidak didukung");
  } catch (e) {
    return gagal(res, 500, e.message || "Terjadi kesalahan di server");
  }
};

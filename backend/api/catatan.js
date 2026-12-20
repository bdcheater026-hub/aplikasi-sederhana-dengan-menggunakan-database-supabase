// =====================================================================
// api/catatan.js   ->   endpoint:  /api/catatan
//
//  GET     /api/catatan         ambil semua catatan
//  POST    /api/catatan         tambah catatan  body: { "tugas_id": 1, "isi": "..." }
//  DELETE  /api/catatan?id=1    hapus 1 catatan
// =====================================================================
const supabase = require("../lib/supabase");
const { setCors, ok, gagal, ambilBody, ambilId, teksWajib } = require("../lib/helper");

module.exports = async function handler(req, res) {
  setCors(res);
  if (req.method === "OPTIONS") return res.status(204).end();

  try {
    // ---------- READ ----------
    if (req.method === "GET") {
      const { data, error } = await supabase
        .from("catatan")
        .select("*")
        .order("id", { ascending: false });
      if (error) throw error;
      return ok(res, data);
    }

    // ---------- CREATE ----------
    if (req.method === "POST") {
      const body = ambilBody(req);
      const isi = teksWajib(body.isi);
      const tugasId = Number(body.tugas_id);
      if (!isi) return gagal(res, 400, "Isi catatan wajib diisi");
      if (!Number.isInteger(tugasId) || tugasId <= 0) return gagal(res, 400, "tugas_id wajib diisi");

      const { data, error } = await supabase
        .from("catatan")
        .insert({ tugas_id: tugasId, isi })
        .select()
        .single();
      if (error) throw error;
      return ok(res, data, 201);
    }

    // ---------- DELETE ----------
    if (req.method === "DELETE") {
      const id = ambilId(req);
      if (!id) return gagal(res, 400, "Parameter id wajib berupa angka");

      const { error } = await supabase.from("catatan").delete().eq("id", id);
      if (error) throw error;
      return ok(res, { sukses: true });
    }

    return gagal(res, 405, "Method tidak didukung");
  } catch (e) {
    return gagal(res, 500, e.message || "Terjadi kesalahan di server");
  }
};

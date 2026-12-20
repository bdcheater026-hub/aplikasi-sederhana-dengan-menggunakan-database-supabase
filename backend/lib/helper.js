// =====================================================================
// lib/helper.js
// Fungsi-fungsi kecil yang dipakai bareng oleh semua endpoint.
// =====================================================================

// Header CORS: biar API bisa dipanggil dari mana saja (aplikasi / browser).
function setCors(res) {
  res.setHeader("Access-Control-Allow-Origin", "*");
  res.setHeader("Access-Control-Allow-Methods", "GET,POST,PATCH,DELETE,OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");
}

// Kirim balasan sukses dalam bentuk JSON.
function ok(res, data, status = 200) {
  res.status(status).json(data);
}

// Kirim balasan error dalam bentuk JSON: { "error": "pesan" }
function gagal(res, status, pesan) {
  res.status(status).json({ error: pesan });
}

// Ambil body request sebagai object (Vercel biasanya sudah mem-parse JSON otomatis).
function ambilBody(req) {
  if (!req.body) return {};
  if (typeof req.body === "string") {
    try {
      return JSON.parse(req.body);
    } catch {
      return {};
    }
  }
  return req.body;
}

// Ambil parameter ?id= dari URL dan pastikan berupa angka.
function ambilId(req) {
  const id = Number(req.query && req.query.id);
  return Number.isInteger(id) && id > 0 ? id : null;
}

// Cek teks tidak kosong. Hasil: teks yang sudah di-trim, atau null kalau kosong.
function teksWajib(nilai) {
  if (typeof nilai !== "string") return null;
  const t = nilai.trim();
  return t.length > 0 ? t : null;
}

module.exports = { setCors, ok, gagal, ambilBody, ambilId, teksWajib };

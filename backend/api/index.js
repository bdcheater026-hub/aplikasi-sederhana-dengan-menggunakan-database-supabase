// =====================================================================
// api/index.js   ->   endpoint:  /api
// Halaman cek: buka https://<domain-vercel-kamu>/api buat memastikan backend hidup.
// =====================================================================
module.exports = function handler(req, res) {
  res.status(200).json({
    pesan: "Backend Aplikasi Tugas Kuliah (Vercel + Supabase) aktif",
    endpoint: ["/api/mata-kuliah", "/api/tugas", "/api/catatan"],
  });
};

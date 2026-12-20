// =====================================================================
// scripts/tes-lokal.js
// Tes semua endpoint API SECARA LOKAL (tanpa deploy) langsung ke Supabase.
//
// Cara pakai (PowerShell):
//   $env:SUPABASE_URL="https://xxxx.supabase.co"
//   $env:SUPABASE_SECRET_KEY="sb_secret_..."
//   npm install
//   npm run test:lokal
//
// Skrip ini bikin data contoh, mengetes CRUD, lalu membersihkan datanya lagi.
// =====================================================================
const mataKuliah = require("../api/mata-kuliah");
const tugas = require("../api/tugas");
const catatan = require("../api/catatan");

// Pura-pura jadi "req" dan "res" milik Vercel supaya handler bisa dipanggil biasa.
async function panggil(handler, method, { query = {}, body } = {}) {
  return new Promise((resolve) => {
    const res = {
      kode: 200,
      headers: {},
      setHeader(k, v) { this.headers[k] = v; },
      status(k) { this.kode = k; return this; },
      json(data) { resolve({ status: this.kode, data }); },
      end() { resolve({ status: this.kode, data: null }); },
    };
    handler({ method, query, body }, res);
  });
}

function cek(nama, kondisi, info = "") {
  console.log(`${kondisi ? "OK   " : "GAGAL"}  ${nama} ${info}`);
  if (!kondisi) process.exitCode = 1;
}

(async () => {
  // 1) CREATE mata kuliah
  let r = await panggil(mataKuliah, "POST", { body: { nama: "Tes Mata Kuliah", dosen: "Pak Tes" } });
  cek("POST /api/mata-kuliah", r.status === 201 && r.data.id, `(id=${r.data && r.data.id})`);
  const mkId = r.data.id;

  // validasi: kosong harus ditolak
  r = await panggil(mataKuliah, "POST", { body: { nama: "", dosen: "" } });
  cek("POST mata kuliah kosong ditolak (400)", r.status === 400);

  // 2) READ mata kuliah
  r = await panggil(mataKuliah, "GET");
  cek("GET /api/mata-kuliah", r.status === 200 && r.data.some((x) => x.id === mkId));

  // 3) CREATE tugas
  r = await panggil(tugas, "POST", { body: { nama: "Tugas Tes", mata_kuliah_id: mkId } });
  cek("POST /api/tugas", r.status === 201 && r.data.mata_kuliah && r.data.mata_kuliah.nama === "Tes Mata Kuliah", "(JOIN mata_kuliah ikut terbawa)");
  const tgId = r.data.id;

  // 4) UPDATE tugas (centang selesai)
  r = await panggil(tugas, "PATCH", { query: { id: String(tgId) }, body: { selesai: true } });
  cek("PATCH /api/tugas (selesai=true)", r.status === 200 && r.data.selesai === true);

  // 5) FILTER belum selesai (tugas tadi sudah selesai, jadi tidak boleh muncul)
  r = await panggil(tugas, "GET", { query: { belum_selesai: "true" } });
  cek("GET /api/tugas?belum_selesai=true", r.status === 200 && !r.data.some((x) => x.id === tgId));
  r = await panggil(tugas, "GET");
  cek("GET /api/tugas (semua)", r.status === 200 && r.data.some((x) => x.id === tgId));

  // 6) CREATE + READ catatan
  r = await panggil(catatan, "POST", { body: { tugas_id: tgId, isi: "Catatan tes" } });
  cek("POST /api/catatan", r.status === 201 && r.data.id);
  const ctId = r.data.id;
  r = await panggil(catatan, "GET");
  cek("GET /api/catatan", r.status === 200 && r.data.some((x) => x.id === ctId));

  // 7) DELETE catatan
  r = await panggil(catatan, "DELETE", { query: { id: String(ctId) } });
  cek("DELETE /api/catatan", r.status === 200);

  // 8) DELETE mata kuliah -> tugas ikut terhapus (CASCADE)
  r = await panggil(mataKuliah, "DELETE", { query: { id: String(mkId) } });
  cek("DELETE /api/mata-kuliah", r.status === 200);
  r = await panggil(tugas, "GET");
  cek("CASCADE: tugas ikut terhapus", r.status === 200 && !r.data.some((x) => x.id === tgId));

  console.log(process.exitCode ? "\nAda tes yang GAGAL." : "\nSemua tes LULUS.");
})();

// =====================================================================
// scripts/tes-live.mjs
// Skrip untuk mengetes seluruh endpoint backend Cloudflare Workers yang
// sudah LIVE di internet (https://api-tugas-kuliah.rafli-tugas.workers.dev).
//
// Cara pakai:
//   node scripts/tes-live.mjs
// =====================================================================

const BASE = process.env.API_URL || "https://api-tugas-kuliah.rafli-tugas.workers.dev";

async function panggil(path, { method = "GET", body } = {}) {
  const res = await fetch(`${BASE}${path}`, {
    method,
    headers: body ? { "Content-Type": "application/json" } : {},
    body: body ? JSON.stringify(body) : undefined,
  });
  const data = await res.json();
  return { status: res.status, data };
}

function cek(nama, kondisi, info = "") {
  console.log(`${kondisi ? "OK   " : "GAGAL"}  ${nama} ${info}`);
  if (!kondisi) process.exitCode = 1;
}

// 0) Cek status root
let r = await panggil("/api");
cek("GET /api (status aktif)", r.status === 200 && r.data.pesan);

// 1) CREATE mata kuliah
r = await panggil("/api/mata-kuliah", {
  method: "POST",
  body: { nama: "Tes Cloudflare", dosen: "Pak Dosen" },
});
cek("POST /api/mata-kuliah", r.status === 201 && r.data.id, `(id=${r.data?.id})`);
const mkId = r.data.id;

// Validasi input kosong
r = await panggil("/api/mata-kuliah", { method: "POST", body: { nama: "", dosen: "" } });
cek("POST mata kuliah kosong ditolak (400)", r.status === 400);

// 2) READ mata kuliah
r = await panggil("/api/mata-kuliah");
cek("GET /api/mata-kuliah", r.status === 200 && r.data.some((x) => x.id === mkId));

// 3) CREATE tugas (cek apakah JOIN mata_kuliah ikut terbawa!)
r = await panggil("/api/tugas", {
  method: "POST",
  body: { nama: "Tugas Cloud", mata_kuliah_id: mkId },
});
cek(
  "POST /api/tugas (+ JOIN mata_kuliah)",
  r.status === 201 && r.data.mata_kuliah?.nama === "Tes Cloudflare"
);
const tgId = r.data.id;

// 4) UPDATE tugas (centang selesai = true)
r = await panggil(`/api/tugas?id=${tgId}`, {
  method: "PATCH",
  body: { selesai: true },
});
cek("PATCH /api/tugas (selesai=true)", r.status === 200 && r.data.selesai === true);

// 5) FILTER belum selesai
r = await panggil("/api/tugas?belum_selesai=true");
cek("GET /api/tugas?belum_selesai=true", r.status === 200 && !r.data.some((x) => x.id === tgId));

// 6) CREATE + READ + DELETE catatan
r = await panggil("/api/catatan", {
  method: "POST",
  body: { tugas_id: tgId, isi: "Catatan lewat Cloudflare Workers" },
});
cek("POST /api/catatan", r.status === 201 && r.data.id);
const ctId = r.data.id;

r = await panggil("/api/catatan");
cek("GET /api/catatan", r.status === 200 && r.data.some((x) => x.id === ctId));

r = await panggil(`/api/catatan?id=${ctId}`, { method: "DELETE" });
cek("DELETE /api/catatan", r.status === 200 && r.data.sukses === true);

// 7) DELETE mata kuliah -> tugas ikut terhapus (ON DELETE CASCADE)
r = await panggil(`/api/mata-kuliah?id=${mkId}`, { method: "DELETE" });
cek("DELETE /api/mata-kuliah", r.status === 200 && r.data.sukses === true);

r = await panggil("/api/tugas");
cek("CASCADE: tugas ikut terhapus", r.status === 200 && !r.data.some((x) => x.id === tgId));

console.log(process.exitCode ? "\nAda tes yang GAGAL." : "\nSemua tes LIVE Cloudflare Workers + Supabase LULUS!");

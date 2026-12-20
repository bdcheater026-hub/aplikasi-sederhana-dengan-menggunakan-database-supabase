// =====================================================================
// lib/supabase.js
// Bikin "client" Supabase yang dipakai oleh semua endpoint API.
//
// PENTING (keamanan):
//  - URL dan SECRET KEY diambil dari Environment Variable di Vercel,
//    BUKAN ditulis langsung di kode. Jadi aman walaupun repo GitHub-nya public.
//  - Secret key cuma boleh ada di backend ini. JANGAN pernah ditaruh di aplikasi Android.
// =====================================================================
const { createClient } = require("@supabase/supabase-js");

// Ambil nilai dari environment variable (diatur di Vercel -> Settings -> Environment Variables)
const SUPABASE_URL = process.env.SUPABASE_URL;
const SUPABASE_SECRET_KEY = process.env.SUPABASE_SECRET_KEY;

// Kalau lupa isi env var, kasih tahu dengan jelas biar gampang debug
if (!SUPABASE_URL || !SUPABASE_SECRET_KEY) {
  throw new Error(
    "SUPABASE_URL dan SUPABASE_SECRET_KEY belum diisi. Isi di Vercel -> Settings -> Environment Variables."
  );
}

// createClient = bikin koneksi ke Supabase.
// persistSession:false karena ini backend (tidak ada login user di sini).
const supabase = createClient(SUPABASE_URL, SUPABASE_SECRET_KEY, {
  auth: { persistSession: false, autoRefreshToken: false },
});

module.exports = supabase;

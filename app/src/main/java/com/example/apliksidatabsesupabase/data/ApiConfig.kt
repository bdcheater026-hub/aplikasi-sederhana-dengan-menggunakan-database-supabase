package com.example.apliksidatabsesupabase.data

/**
 * ApiConfig.kt
 *
 * Tempat menyimpan ALAMAT backend. Kalau backend di Vercel sudah di-deploy,
 * ganti BASE_URL di bawah dengan domain Vercel kamu.
 *
 * Contoh:  "https://aplikasi-tugas-kuliah.vercel.app/"
 *
 * Aturan: harus diawali https:// dan DIAKHIRI tanda garis miring "/".
 *
 * Catatan keamanan: di aplikasi ini TIDAK ada key Supabase sama sekali.
 * Aplikasi cuma ngobrol dengan backend Vercel, lalu backend yang ngobrol dengan Supabase
 * (pakai secret key yang disimpan aman di Environment Variable Vercel).
 */
object ApiConfig {
    // TODO: GANTI dengan URL project Vercel kamu setelah deploy
    const val BASE_URL = "https://GANTI-DENGAN-URL-VERCEL-KAMU.vercel.app/"
}

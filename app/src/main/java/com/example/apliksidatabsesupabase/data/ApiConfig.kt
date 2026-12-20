package com.example.apliksidatabsesupabase.data

/**
 * ApiConfig.kt
 *
 * Tempat menyimpan ALAMAT backend Cloudflare Workers yang sudah di-deploy online.
 * Aturan Retrofit: harus diawali https:// dan DIAKHIRI tanda garis miring "/".
 *
 * Catatan keamanan: di aplikasi Android ini TIDAK ada kunci rahasia Supabase sama sekali.
 * Aplikasi hanya memanggil backend Cloudflare Workers, lalu Worker yang memanggil Supabase
 * menggunakan SUPABASE_SECRET_KEY yang tersimpan terenkripsi di server Cloudflare.
 */
object ApiConfig {
    // URL live backend Cloudflare Workers milik aplikasi ini
    const val BASE_URL = "https://api-tugas-kuliah.rafli-tugas.workers.dev/"
}

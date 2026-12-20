package com.example.apliksidatabsesupabase.data

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * ApiService.kt
 *
 * Daftar "pintu" (endpoint) ke backend Cloudflare Workers. Retrofit membuat kodenya otomatis
 * dari interface ini, kita tinggal panggil fungsinya.
 *
 *  @GET    = ambil data      (READ)
 *  @POST   = tambah data     (CREATE)
 *  @PATCH  = ubah data       (UPDATE)
 *  @DELETE = hapus data      (DELETE)
 *
 * `suspend` = fungsi jalan di background (tidak bikin layar macet saat nunggu internet).
 */
interface ApiService {

    // ---------------- MATA KULIAH ----------------

    // GET https://.../api/mata-kuliah  -> daftar semua mata kuliah
    @GET("api/mata-kuliah")
    suspend fun ambilMataKuliah(): List<MataKuliah>

    // POST https://.../api/mata-kuliah  -> tambah mata kuliah (data dikirim lewat @Body)
    @POST("api/mata-kuliah")
    suspend fun tambahMataKuliah(@Body request: BuatMataKuliahRequest): MataKuliah

    // DELETE https://.../api/mata-kuliah?id=1  -> hapus mata kuliah
    @DELETE("api/mata-kuliah")
    suspend fun hapusMataKuliah(@Query("id") id: Long): SuksesResponse

    // ---------------- TUGAS ----------------

    // GET https://.../api/tugas?belum_selesai=true  -> daftar tugas (filter belum selesai bersifat opsional)
    @GET("api/tugas")
    suspend fun ambilTugas(@Query("belum_selesai") belumSelesai: Boolean? = null): List<Tugas>

    // POST https://.../api/tugas  -> tambah tugas
    @POST("api/tugas")
    suspend fun tambahTugas(@Body request: BuatTugasRequest): Tugas

    // PATCH https://.../api/tugas?id=1  -> ubah tugas (nama / mata kuliah / status selesai)
    @PATCH("api/tugas")
    suspend fun ubahTugas(@Query("id") id: Long, @Body request: UbahTugasRequest): Tugas

    // DELETE https://.../api/tugas?id=1  -> hapus tugas
    @DELETE("api/tugas")
    suspend fun hapusTugas(@Query("id") id: Long): SuksesResponse

    // ---------------- CATATAN ----------------

    // GET https://.../api/catatan  -> semua catatan
    @GET("api/catatan")
    suspend fun ambilCatatan(): List<Catatan>

    // POST https://.../api/catatan  -> tambah catatan
    @POST("api/catatan")
    suspend fun tambahCatatan(@Body request: BuatCatatanRequest): Catatan

    // DELETE https://.../api/catatan?id=1  -> hapus catatan
    @DELETE("api/catatan")
    suspend fun hapusCatatan(@Query("id") id: Long): SuksesResponse
}

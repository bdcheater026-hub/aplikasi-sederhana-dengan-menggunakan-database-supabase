package com.example.apliksidatabsesupabase.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import java.io.IOException

/**
 * TugasRepository.kt
 *
 * Repository = perantara antara ViewModel dan sumber data.
 * Sekarang sumber datanya: backend Cloudflare Workers (-> Supabase) dan DataStore (pengaturan kecil).
 *
 * Semua fungsi jaringan mengembalikan `Result`:
 *  - Result.success(data)  kalau berhasil
 *  - Result.failure(error) kalau gagal (pesan error sudah dibuat ramah pengguna)
 * Jadi ViewModel tidak perlu pusing menangani try-catch.
 */
class TugasRepository(
    private val api: ApiService = RetrofitClient.api,
    private val pengaturan: PengaturanDataStore
) {
    // ---------- Pengaturan (disimpan di HP lewat DataStore) ----------
    val namaPengguna: Flow<String> = pengaturan.namaPengguna
    val hanyaBelumSelesai: Flow<Boolean> = pengaturan.hanyaBelumSelesai

    suspend fun simpanNama(nama: String) = pengaturan.simpanNama(nama)
    suspend fun simpanHanyaBelumSelesai(nilai: Boolean) = pengaturan.simpanHanyaBelumSelesai(nilai)

    // ---------- Mata kuliah (tabel mata_kuliah di Supabase) ----------
    suspend fun ambilMataKuliah() = panggilApi { api.ambilMataKuliah() }

    suspend fun tambahMataKuliah(nama: String, dosen: String) =
        panggilApi { api.tambahMataKuliah(BuatMataKuliahRequest(nama, dosen)) }

    suspend fun hapusMataKuliah(id: Long) = panggilApi { api.hapusMataKuliah(id) }

    // ---------- Tugas (tabel tugas di Supabase) ----------
    // Kalau hanyaBelumSelesai = true, server hanya mengirim tugas yang belum selesai
    suspend fun ambilTugas(hanyaBelumSelesai: Boolean) =
        panggilApi { api.ambilTugas(if (hanyaBelumSelesai) true else null) }

    suspend fun tambahTugas(nama: String, mataKuliahId: Long) =
        panggilApi { api.tambahTugas(BuatTugasRequest(nama, mataKuliahId)) }

    // Ubah nama & mata kuliah sebuah tugas
    suspend fun ubahTugas(id: Long, nama: String, mataKuliahId: Long) =
        panggilApi { api.ubahTugas(id, UbahTugasRequest(nama = nama, mataKuliahId = mataKuliahId)) }

    // Balik status selesai <-> belum selesai
    suspend fun ubahStatusSelesai(id: Long, selesai: Boolean) =
        panggilApi { api.ubahTugas(id, UbahTugasRequest(selesai = selesai)) }

    suspend fun hapusTugas(id: Long) = panggilApi { api.hapusTugas(id) }

    // ---------- Catatan (tabel catatan di Supabase) ----------
    suspend fun ambilCatatan() = panggilApi { api.ambilCatatan() }

    suspend fun tambahCatatan(tugasId: Long, isi: String) =
        panggilApi { api.tambahCatatan(BuatCatatanRequest(tugasId, isi)) }

    suspend fun hapusCatatan(id: Long) = panggilApi { api.hapusCatatan(id) }

    /**
     * Pembungkus semua panggilan ke server.
     * Menangkap error dan mengubahnya jadi pesan yang gampang dimengerti.
     */
    private suspend inline fun <T> panggilApi(blok: () -> T): Result<T> = try {
        Result.success(blok())
    } catch (e: CancellationException) {
        throw e // pembatalan coroutine jangan ditelan
    } catch (e: IOException) {
        // Tidak ada internet / server tidak ketemu (misal BASE_URL belum diganti)
        Result.failure(
            Exception(
                "Tidak bisa terhubung ke server. Cek koneksi internet HP/emulator " +
                    "dan pastikan backend Cloudflare Workers di ApiConfig.kt aktif."
            )
        )
    } catch (e: HttpException) {
        // Server membalas dengan error. Ambil pesan { "error": "..." } dari backend kalau ada
        val pesanServer = try {
            e.response()?.errorBody()?.string()?.let {
                RetrofitClient.json.decodeFromString<ErrorResponse>(it).error
            }
        } catch (ex: Exception) {
            null
        }
        Result.failure(Exception(pesanServer?.takeIf { it.isNotBlank() } ?: "Server error (HTTP ${e.code()})"))
    } catch (e: Exception) {
        Result.failure(Exception(e.message ?: "Terjadi kesalahan"))
    }
}

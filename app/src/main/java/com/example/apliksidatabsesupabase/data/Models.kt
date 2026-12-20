package com.example.apliksidatabsesupabase.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Models.kt
 *
 * Isinya class-class Kotlin yang bentuknya SAMA dengan JSON dari backend (Cloudflare Workers).
 * Library kotlinx.serialization otomatis mengubah JSON <-> object Kotlin.
 *
 * @Serializable = class ini boleh diubah dari/ke JSON
 * @SerialName   = nama field di JSON (di database pakai snake_case, di Kotlin pakai camelCase)
 *
 * Ada 3 tabel di Supabase: mata_kuliah, tugas, catatan.
 */

// ===================== TABEL 1: mata_kuliah =====================
@Serializable
data class MataKuliah(
    val id: Long = 0,        // id (primary key) dibuat otomatis oleh database
    val nama: String,        // nama mata kuliah
    val dosen: String        // nama dosen pengampu
)

// Versi ringkas mata kuliah yang ikut terbawa di dalam data tugas (hasil JOIN di backend)
@Serializable
data class MataKuliahRingkas(
    val nama: String,
    val dosen: String
)

// ===================== TABEL 2: tugas =====================
@Serializable
data class Tugas(
    val id: Long = 0,

    val nama: String,                                    // nama tugas

    // foreign key ke tabel mata_kuliah
    @SerialName("mata_kuliah_id")
    val mataKuliahId: Long,

    val selesai: Boolean = false,                        // false = belum selesai, true = selesai

    // waktu dibuat (teks format ISO dari Supabase, nanti dirapikan pakai formatWaktu())
    @SerialName("created_at")
    val dibuatPada: String = "",

    // Data mata kuliah yang ikut terbawa karena backend melakukan JOIN
    @SerialName("mata_kuliah")
    val mataKuliah: MataKuliahRingkas? = null
)

// ===================== TABEL 3: catatan =====================
@Serializable
data class Catatan(
    val id: Long = 0,

    // foreign key ke tabel tugas
    @SerialName("tugas_id")
    val tugasId: Long,

    val isi: String,                                     // isi catatan

    @SerialName("created_at")
    val dibuatPada: String = ""
)

// ===================== Bentuk data yang DIKIRIM ke backend =====================

// Body untuk POST /api/mata-kuliah
@Serializable
data class BuatMataKuliahRequest(val nama: String, val dosen: String)

// Body untuk POST /api/tugas
@Serializable
data class BuatTugasRequest(
    val nama: String,
    @SerialName("mata_kuliah_id") val mataKuliahId: Long
)

// Body untuk PATCH /api/tugas?id=...
// Semua field boleh null: field yang null TIDAK dikirim, jadi hanya yang diisi yang diubah.
@Serializable
data class UbahTugasRequest(
    val nama: String? = null,
    @SerialName("mata_kuliah_id") val mataKuliahId: Long? = null,
    val selesai: Boolean? = null
)

// Body untuk POST /api/catatan
@Serializable
data class BuatCatatanRequest(
    @SerialName("tugas_id") val tugasId: Long,
    val isi: String
)

// Balasan backend untuk DELETE: { "sukses": true }
@Serializable
data class SuksesResponse(val sukses: Boolean = true)

// Format body error dari backend: { "error": "pesan error" }
@Serializable
data class ErrorResponse(val error: String = "")

/**
 * Mengubah waktu dari Supabase (contoh "2026-12-20T16:27:59.123+00:00")
 * jadi teks yang enak dibaca di jam HP (contoh "20 Des 2026, 23:27").
 */
fun formatWaktu(iso: String): String {
    if (iso.isBlank()) return ""
    return try {
        OffsetDateTime.parse(iso)
            .atZoneSameInstant(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")))
    } catch (e: Exception) {
        iso // kalau gagal diubah, tampilkan apa adanya
    }
}

package com.example.apliksidatabsesupabase.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Membuat DataStore bernama "pengaturan_tugas" (tempat nyimpen pengaturan kecil, bentuknya key-value)
private val Context.pengaturanDataStore by preferencesDataStore(name = "pengaturan_tugas")

// Daftar "kunci" (key) untuk tiap data yang disimpan
private object KunciPengaturan {
    val NAMA_PENGGUNA = stringPreferencesKey("nama_pengguna")           // teks nama mahasiswa
    val HANYA_BELUM_SELESAI = booleanPreferencesKey("hanya_belum_selesai") // true/false status filter
}

/**
 * Menyimpan pengaturan sederhana di HP: nama mahasiswa dan saklar filter "Hanya Belum Selesai".
 * Data kecil pribadi begini lebih cocok pakai DataStore di HP, sedangkan data utama
 * (mata kuliah, tugas, catatan) disimpan online di database Supabase lewat backend Cloudflare Workers.
 */
class PengaturanDataStore(private val context: Context) {

    // Baca nama mahasiswa. Kalau belum pernah disimpan, hasilnya string kosong ""
    val namaPengguna: Flow<String> = context.pengaturanDataStore.data.map { preferensi ->
        preferensi[KunciPengaturan.NAMA_PENGGUNA] ?: ""
    }

    // Baca status filter. Kalau belum pernah diatur, default-nya false (mati)
    val hanyaBelumSelesai: Flow<Boolean> = context.pengaturanDataStore.data.map { preferensi ->
        preferensi[KunciPengaturan.HANYA_BELUM_SELESAI] ?: false
    }

    // Simpan nama mahasiswa (spasi di awal/akhir dibuang pakai trim)
    suspend fun simpanNama(nama: String) {
        context.pengaturanDataStore.edit { preferensi ->
            preferensi[KunciPengaturan.NAMA_PENGGUNA] = nama.trim()
        }
    }

    // Simpan status filter (true = hanya tampilkan yang belum selesai)
    suspend fun simpanHanyaBelumSelesai(hanyaBelumSelesai: Boolean) {
        context.pengaturanDataStore.edit { preferensi ->
            preferensi[KunciPengaturan.HANYA_BELUM_SELESAI] = hanyaBelumSelesai
        }
    }
}

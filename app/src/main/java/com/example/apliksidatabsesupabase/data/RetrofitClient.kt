package com.example.apliksidatabsesupabase.data

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * RetrofitClient.kt
 *
 * Menyiapkan "alat telepon" ke backend: alamat (BASE_URL), batas waktu tunggu,
 * dan aturan konversi JSON. `object` = hanya dibuat satu kali (singleton).
 */
object RetrofitClient {

    // Aturan baca/tulis JSON
    val json = Json {
        ignoreUnknownKeys = true   // kalau ada field JSON yang tidak dikenal, abaikan (tidak error)
        coerceInputValues = true   // nilai null untuk field non-null diganti nilai default
        explicitNulls = false      // field bernilai null tidak ikut dikirim ke server
    }

    // OkHttp = mesin yang benar-benar mengirim request lewat internet
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS) // maksimal nunggu tersambung
        .readTimeout(20, TimeUnit.SECONDS)    // maksimal nunggu balasan
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    // `by lazy` = baru dibuat saat pertama kali dipakai
    val api: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(okHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ApiService::class.java)
    }
}

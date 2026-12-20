package com.example.apliksidatabsesupabase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.apliksidatabsesupabase.ui.TugasScreen
import com.example.apliksidatabsesupabase.ui.theme.ApliksidatabsesupabaseTheme

/**
 * MainActivity = halaman pertama yang dibuka saat aplikasi dijalankan.
 * Isinya cuma memasang tema dan menampilkan layar utama (TugasScreen).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Tampilan penuh sampai ke area status bar & navigation bar
        enableEdgeToEdge()
        // setContent = tempat nulis tampilan pakai Jetpack Compose
        setContent {
            // Pasang tema (warna & font) ke seluruh aplikasi
            ApliksidatabsesupabaseTheme {
                // Scaffold = kerangka dasar layar, innerPadding supaya isi tidak ketutup status bar
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        // Layar utama: daftar tugas kuliah
                        TugasScreen()
                    }
                }
            }
        }
    }
}

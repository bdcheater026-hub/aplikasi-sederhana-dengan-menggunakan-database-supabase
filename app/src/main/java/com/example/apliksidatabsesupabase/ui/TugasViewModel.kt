package com.example.apliksidatabsesupabase.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.apliksidatabsesupabase.data.PengaturanDataStore
import com.example.apliksidatabsesupabase.data.Tugas
import com.example.apliksidatabsesupabase.data.TugasRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel = "otak" dari layar.
 * Tugasnya: terima aksi dari layar (event), kirim ke backend lewat Repository,
 * lalu update state supaya layar ikut berubah.
 * Keuntungannya: data tidak hilang walaupun HP diputar (rotate).
 *
 * Alur data: Layar -> ViewModel -> Repository -> Backend Cloudflare Workers -> Supabase
 */
class TugasViewModel(application: Application) : AndroidViewModel(application) {

    // Repository: pintu untuk ngobrol dengan backend & DataStore
    private val repository = TugasRepository(pengaturan = PengaturanDataStore(application))

    // _uiState = state yang bisa diubah (private), uiState = versi baca-saja yang dilihat layar
    private val _uiState = MutableStateFlow(TugasUiState())
    val uiState: StateFlow<TugasUiState> = _uiState.asStateFlow()

    // Penanda: kolom nama mahasiswa baru diisi dari data tersimpan satu kali saja di awal
    private var namaInputDisiapkan = false

    // Blok init jalan otomatis saat ViewModel dibuat
    init {
        // Pantau nama mahasiswa yang tersimpan di HP (DataStore)
        viewModelScope.launch {
            repository.namaPengguna.collect { nama ->
                _uiState.update { state ->
                    val namaInput = if (namaInputDisiapkan) state.namaMahasiswaInput else nama
                    namaInputDisiapkan = true
                    state.copy(namaMahasiswaTersimpan = nama, namaMahasiswaInput = namaInput)
                }
            }
        }
        // Pantau saklar filter. Tiap berubah (dan saat pertama dibuka), ambil ulang data dari server.
        viewModelScope.launch {
            repository.hanyaBelumSelesai.collect { hanyaBelum ->
                _uiState.update { it.copy(hanyaBelumSelesai = hanyaBelum) }
                muatUlang()
            }
        }
    }

    // Pintu masuk semua aksi dari layar. `when` memilih fungsi sesuai jenis event-nya.
    fun onEvent(event: TugasEvent) {
        when (event) {
            // --- Tugas ---
            is TugasEvent.NamaTugasBerubah ->
                _uiState.update { it.copy(namaTugasInput = event.nilai, pesan = null) }
            is TugasEvent.MataKuliahDipilih ->
                _uiState.update { it.copy(mataKuliahDipilihId = event.id, pesan = null) }
            TugasEvent.Simpan -> simpan()
            is TugasEvent.ToggleSelesai -> toggleSelesai(event.tugas)
            is TugasEvent.Hapus -> hapus(event.id)
            // Mode edit: isi form dengan data tugas yang mau diubah
            is TugasEvent.MulaiUbah -> _uiState.update {
                it.copy(
                    tugasYangDiedit = event.tugas,
                    namaTugasInput = event.tugas.nama,
                    mataKuliahDipilihId = event.tugas.mataKuliahId,
                    pesan = null
                )
            }
            TugasEvent.BatalUbah -> bersihkanForm()

            // --- Mata kuliah ---
            is TugasEvent.NamaMkBerubah ->
                _uiState.update { it.copy(namaMkInput = event.nilai, pesan = null) }
            is TugasEvent.DosenMkBerubah ->
                _uiState.update { it.copy(dosenMkInput = event.nilai, pesan = null) }
            TugasEvent.SimpanMataKuliah -> simpanMataKuliah()
            is TugasEvent.HapusMataKuliah -> hapusMataKuliah(event.id)

            // --- Catatan ---
            is TugasEvent.TambahCatatan -> tambahCatatan(event.tugasId, event.isi)
            is TugasEvent.HapusCatatan -> hapusCatatan(event.id)

            // --- Pengaturan & muat ulang ---
            is TugasEvent.NamaMahasiswaBerubah ->
                _uiState.update { it.copy(namaMahasiswaInput = event.nilai) }
            TugasEvent.SimpanNamaMahasiswa -> simpanNama()
            is TugasEvent.HanyaBelumSelesaiBerubah -> ubahFilter(event.nilai)
            TugasEvent.MuatUlang -> viewModelScope.launch { muatUlang() }
        }
    }

    /**
     * READ: ambil semua data dari server (mata kuliah, tugas, catatan) sekaligus.
     * `async` = ketiga request dijalankan bersamaan supaya lebih cepat.
     */
    private suspend fun muatUlang() {
        val filter = _uiState.value.hanyaBelumSelesai

        // Jalankan 3 request secara paralel, lalu tunggu semuanya selesai (await)
        val (mk, tugas, catatan) = coroutineScope {
            val a = async { repository.ambilMataKuliah() }
            val b = async { repository.ambilTugas(filter) }
            val c = async { repository.ambilCatatan() }
            Triple(a.await(), b.await(), c.await())
        }

        // Kalau salah satu gagal, tampilkan pesan error-nya
        val error = mk.exceptionOrNull() ?: tugas.exceptionOrNull() ?: catatan.exceptionOrNull()
        if (error != null) {
            _uiState.update {
                it.copy(sedangMemuat = false, pesan = error.message, pesanError = true)
            }
            return
        }

        // Semua berhasil -> simpan ke state supaya layar ter-update
        val daftarMk = mk.getOrThrow()
        _uiState.update { state ->
            // Kalau mata kuliah yang dipilih sudah tidak ada (dihapus), pilih yang pertama
            val dipilih = state.mataKuliahDipilihId
                ?.takeIf { id -> daftarMk.any { it.id == id } }
                ?: daftarMk.firstOrNull()?.id
            state.copy(
                daftar = tugas.getOrThrow(),
                daftarMataKuliah = daftarMk,
                catatanPerTugas = catatan.getOrThrow().groupBy { it.tugasId },
                mataKuliahDipilihId = dipilih,
                sedangMemuat = false
            )
        }
    }

    // Tampilkan pesan di layar (error = true -> warna merah)
    private fun tampilkanPesan(teks: String, error: Boolean = false) {
        _uiState.update { it.copy(pesan = teks, pesanError = error) }
    }

    // Simpan tugas: kalau lagi mode edit -> UPDATE (PATCH), kalau tidak -> INSERT (POST)
    private fun simpan() {
        val sekarang = _uiState.value
        val mataKuliahId = sekarang.mataKuliahDipilihId

        // Validasi: nama tugas tidak boleh kosong & harus sudah pilih mata kuliah
        if (sekarang.namaTugasInput.isBlank() || mataKuliahId == null) {
            tampilkanPesan("Nama tugas wajib diisi dan Mata Kuliah wajib dipilih!", error = true)
            return
        }
        val nama = sekarang.namaTugasInput.trim()
        val yangDiedit = sekarang.tugasYangDiedit

        // launch = jalankan di background (tidak boleh akses internet di thread utama)
        viewModelScope.launch {
            if (yangDiedit == null) {
                repository.tambahTugas(nama, mataKuliahId)
                    .onSuccess {
                        _uiState.update { it.copy(namaTugasInput = "") }
                        tampilkanPesan("Tugas berhasil ditambahkan")
                        muatUlang()
                    }
                    .onFailure { tampilkanPesan(it.message ?: "Gagal menambah tugas", true) }
            } else {
                repository.ubahTugas(yangDiedit.id, nama, mataKuliahId)
                    .onSuccess {
                        _uiState.update { it.copy(namaTugasInput = "", tugasYangDiedit = null) }
                        tampilkanPesan("Tugas berhasil diperbarui")
                        muatUlang()
                    }
                    .onFailure { tampilkanPesan(it.message ?: "Gagal memperbarui tugas", true) }
            }
        }
    }

    // Balik status selesai <-> belum selesai (centang checkbox)
    private fun toggleSelesai(tugas: Tugas) {
        viewModelScope.launch {
            repository.ubahStatusSelesai(tugas.id, !tugas.selesai)
                .onSuccess { muatUlang() }
                .onFailure { tampilkanPesan(it.message ?: "Gagal mengubah status", true) }
        }
    }

    // Hapus tugas (DELETE)
    private fun hapus(id: Long) {
        viewModelScope.launch {
            repository.hapusTugas(id)
                .onSuccess {
                    // Kalau tugas yang dihapus lagi diedit, form edit ikut dibersihkan
                    _uiState.update { state ->
                        if (state.tugasYangDiedit?.id == id) {
                            state.copy(tugasYangDiedit = null, namaTugasInput = "")
                        } else state
                    }
                    tampilkanPesan("Tugas dihapus")
                    muatUlang()
                }
                .onFailure { tampilkanPesan(it.message ?: "Gagal menghapus tugas", true) }
        }
    }

    // Tambah mata kuliah baru (POST ke tabel mata_kuliah)
    private fun simpanMataKuliah() {
        val state = _uiState.value
        // Validasi: nama mata kuliah & dosen wajib diisi
        if (state.namaMkInput.isBlank() || state.dosenMkInput.isBlank()) {
            tampilkanPesan("Nama mata kuliah dan dosen wajib diisi!", error = true)
            return
        }
        viewModelScope.launch {
            repository.tambahMataKuliah(state.namaMkInput.trim(), state.dosenMkInput.trim())
                .onSuccess {
                    _uiState.update { it.copy(namaMkInput = "", dosenMkInput = "") }
                    tampilkanPesan("Mata kuliah berhasil ditambahkan")
                    muatUlang()
                }
                .onFailure { tampilkanPesan(it.message ?: "Gagal menambah mata kuliah", true) }
        }
    }

    // Hapus mata kuliah. Tugas & catatan di dalamnya ikut terhapus (ON DELETE CASCADE di database)
    private fun hapusMataKuliah(id: Long) {
        viewModelScope.launch {
            repository.hapusMataKuliah(id)
                .onSuccess {
                    _uiState.update { state ->
                        if (state.tugasYangDiedit?.mataKuliahId == id) {
                            state.copy(tugasYangDiedit = null, namaTugasInput = "")
                        } else state
                    }
                    tampilkanPesan("Mata kuliah beserta tugasnya dihapus")
                    muatUlang()
                }
                .onFailure { tampilkanPesan(it.message ?: "Gagal menghapus mata kuliah", true) }
        }
    }

    // Tambah catatan ke sebuah tugas (kalau isinya kosong, abaikan)
    private fun tambahCatatan(tugasId: Long, isi: String) {
        if (isi.isBlank()) return
        viewModelScope.launch {
            repository.tambahCatatan(tugasId, isi.trim())
                .onSuccess { muatUlang() }
                .onFailure { tampilkanPesan(it.message ?: "Gagal menambah catatan", true) }
        }
    }

    // Hapus satu catatan
    private fun hapusCatatan(id: Long) {
        viewModelScope.launch {
            repository.hapusCatatan(id)
                .onSuccess { muatUlang() }
                .onFailure { tampilkanPesan(it.message ?: "Gagal menghapus catatan", true) }
        }
    }

    // Simpan nama mahasiswa ke DataStore (di HP, bukan di server)
    private fun simpanNama() {
        viewModelScope.launch { repository.simpanNama(_uiState.value.namaMahasiswaInput) }
    }

    // Simpan status saklar filter ke DataStore. Nanti otomatis memicu muatUlang() lewat init di atas.
    private fun ubahFilter(hanyaBelum: Boolean) {
        viewModelScope.launch { repository.simpanHanyaBelumSelesai(hanyaBelum) }
    }

    // Kosongkan form tugas & keluar dari mode edit
    private fun bersihkanForm() {
        _uiState.update { it.copy(namaTugasInput = "", tugasYangDiedit = null, pesan = null) }
    }
}

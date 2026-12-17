package com.example.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RaportDatabase
import com.example.model.*
import com.example.repository.AcademicRepository
import com.example.repository.AuthRepository
import com.example.repository.ClusteringRepository
import com.example.utils.SessionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = RaportDatabase.getInstance(application).raportDao()
    private val sessionManager = SessionManager(application)
    private val authRepository = AuthRepository(dao, sessionManager)
    private val academicRepository = AcademicRepository(dao)
    private val clusteringRepository = ClusteringRepository(dao)

    private val _isSeedReady = MutableStateFlow(false)
    val isSeedReady: StateFlow<Boolean> = _isSeedReady.asStateFlow()

    val authState: StateFlow<AuthSessionState> = authRepository.currentUserIdFlow
        .flatMapLatest { uid ->
            if (uid.isNullOrBlank()) {
                flowOf<AuthSessionState>(AuthSessionState.Unauthenticated)
            } else {
                authRepository.observeUser(uid).map { user ->
                    if (user == null || !user.statusAktif) {
                        AuthSessionState.Unauthenticated
                    } else {
                        AuthSessionState.Authenticated(user)
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthSessionState.Loading)

    private val academicCoreFlow = combine(
        academicRepository.usersFlow,
        academicRepository.jurusanFlow,
        academicRepository.tahunAjaranFlow,
        academicRepository.semesterFlow,
        academicRepository.kelasFlow
    ) { users, jurusan, tahun, semester, kelas ->
        listOf(users, jurusan, tahun, semester, kelas)
    }

    private val academicDataFlow = combine(
        academicRepository.siswaFlow,
        academicRepository.mapelFlow,
        academicRepository.guruPengampuFlow,
        academicRepository.nilaiFlow,
        academicRepository.aktivitasFlow
    ) { siswa, mapel, pengampu, nilai, aktivitas ->
        listOf(siswa, mapel, pengampu, nilai, aktivitas)
    }

    private val clusteringDataFlow = combine(
        clusteringRepository.sesiListFlow,
        clusteringRepository.allHasilFlow,
        clusteringRepository.allCentroidsFlow
    ) { sesi, hasil, centroids ->
        Triple(sesi, hasil, centroids)
    }

    @Suppress("UNCHECKED_CAST")
    val appData: StateFlow<AppDataSnapshot> = combine(
        academicCoreFlow,
        academicDataFlow,
        clusteringDataFlow
    ) { core, data, clust ->
        AppDataSnapshot(
            users = core[0] as List<UserEntity>,
            jurusanList = core[1] as List<JurusanEntity>,
            tahunAjaranList = core[2] as List<TahunAjaranEntity>,
            semesterList = core[3] as List<SemesterEntity>,
            kelasList = core[4] as List<KelasEntity>,
            siswaList = data[0] as List<SiswaEntity>,
            mapelList = data[1] as List<MataPelajaranEntity>,
            guruPengampuList = data[2] as List<GuruPengampuEntity>,
            nilaiList = data[3] as List<NilaiEntity>,
            aktivitasList = data[4] as List<AktivitasEntity>,
            sesiClusteringList = clust.first,
            allHasilClustering = clust.second,
            allCentroids = clust.third
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppDataSnapshot())

    private val _selectedSesiId = MutableStateFlow<String?>(null)
    val selectedSesiId: StateFlow<String?> = _selectedSesiId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableSharedFlow<Pair<Boolean, String>>(extraBufferCapacity = 4)
    val feedbackMessage: SharedFlow<Pair<Boolean, String>> = _feedbackMessage.asSharedFlow()

    private val _resetTargetUser = MutableStateFlow<UserEntity?>(null)
    val resetTargetUser: StateFlow<UserEntity?> = _resetTargetUser.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.ensureSeeded()
            _isSeedReady.value = true
        }
    }

    private fun currentUserOrNull(): UserEntity? =
        (authState.value as? AuthSessionState.Authenticated)?.user

    fun notifyMessage(success: Boolean, message: String) {
        _feedbackMessage.tryEmit(success to message)
    }

    fun selectClusteringSession(sesiId: String?) {
        _selectedSesiId.value = sesiId
    }

    // --- AUTH ---
    fun login(identifier: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = authRepository.login(identifier, password)
            _isBusy.value = false
            res.onSuccess {
                notifyMessage(true, "Selamat datang, ${it.nama}.")
                onSuccess()
            }.onFailure {
                notifyMessage(false, it.message ?: "Login gagal.")
            }
        }
    }

    fun verifyResetAccount(identifier: String, onVerified: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = authRepository.verifyAccountForReset(identifier)
            _isBusy.value = false
            res.onSuccess {
                _resetTargetUser.value = it
                onVerified()
            }.onFailure {
                notifyMessage(false, it.message ?: "Akun tidak ditemukan.")
            }
        }
    }

    fun completePasswordReset(newPassword: String, confirmPassword: String, onSuccess: () -> Unit) {
        val target = _resetTargetUser.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = authRepository.resetPassword(target.uid, newPassword, confirmPassword)
            _isBusy.value = false
            res.onSuccess {
                _resetTargetUser.value = null
                notifyMessage(true, "Password berhasil diatur ulang. Silakan login.")
                onSuccess()
            }.onFailure {
                notifyMessage(false, it.message ?: "Gagal mengatur ulang password.")
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            _selectedSesiId.value = null
            onDone()
        }
    }

    // --- PENGATURAN AKUN ---
    fun updateUsername(newUsername: String) {
        val user = currentUserOrNull() ?: return
        viewModelScope.launch {
            val res = authRepository.updateUsername(user.uid, newUsername)
            res.onSuccess { notifyMessage(true, "Username berhasil diubah menjadi @${it.username}.") }
                .onFailure { notifyMessage(false, it.message ?: "Gagal memperbarui username.") }
        }
    }

    fun updateEmail(newEmail: String, currentPassword: String) {
        val user = currentUserOrNull() ?: return
        viewModelScope.launch {
            val res = authRepository.updateEmail(user.uid, newEmail, currentPassword)
            res.onSuccess { notifyMessage(true, "Email berhasil diperbarui dan terverifikasi.") }
                .onFailure { notifyMessage(false, it.message ?: "Gagal memperbarui email.") }
        }
    }

    fun changePassword(oldPass: String, newPass: String, confirmPass: String, onCleared: () -> Unit) {
        val user = currentUserOrNull() ?: return
        viewModelScope.launch {
            val res = authRepository.changePassword(user.uid, oldPass, newPass, confirmPass)
            res.onSuccess {
                notifyMessage(true, "Password akun berhasil diperbarui.")
                onCleared()
            }.onFailure {
                notifyMessage(false, it.message ?: "Gagal mengganti password.")
            }
        }
    }

    // --- ADMIN USER CRUD ---
    fun saveUser(
        uid: String?,
        nama: String,
        username: String,
        email: String,
        role: UserRole,
        plainPassword: String?,
        statusAktif: Boolean,
        onDone: () -> Unit
    ) {
        val actor = currentUserOrNull() ?: return
        if (UserRole.fromString(actor.role) != UserRole.ADMIN) {
            notifyMessage(false, "Hanya Administrator yang berhak mengelola akun pengguna.")
            return
        }
        viewModelScope.launch {
            val res = authRepository.adminSaveUser(uid, nama, username, email, role, plainPassword, statusAktif, actor.nama)
            res.onSuccess {
                notifyMessage(true, "Data pengguna ${it.nama} tersimpan.")
                onDone()
            }.onFailure { notifyMessage(false, it.message ?: "Gagal menyimpan pengguna.") }
        }
    }

    fun deleteUser(uid: String) {
        val actor = currentUserOrNull() ?: return
        if (UserRole.fromString(actor.role) != UserRole.ADMIN) return
        viewModelScope.launch {
            val res = authRepository.adminDeleteUser(uid, actor.uid, actor.nama)
            res.onSuccess { notifyMessage(true, "Akun pengguna berhasil dihapus.") }
                .onFailure { notifyMessage(false, it.message ?: "Gagal menghapus akun.") }
        }
    }

    // --- JURUSAN, TAHUN AJARAN, SEMESTER ---
    fun saveJurusan(id: String?, kode: String, nama: String, onDone: () -> Unit) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.saveJurusan(id, kode, nama, actor)
                .onSuccess { notifyMessage(true, "Jurusan berhasil disimpan."); onDone() }
                .onFailure { notifyMessage(false, it.message ?: "Gagal menyimpan jurusan.") }
        }
    }

    fun deleteJurusan(id: String) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.deleteJurusan(id, actor)
            notifyMessage(true, "Jurusan dihapus.")
        }
    }

    fun saveTahunAjaran(id: String?, nama: String, aktif: Boolean, onDone: () -> Unit) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.saveTahunAjaran(id, nama, aktif, actor)
                .onSuccess { notifyMessage(true, "Tahun ajaran disimpan."); onDone() }
                .onFailure { notifyMessage(false, it.message ?: "Gagal menyimpan tahun ajaran.") }
        }
    }

    fun activateTahunAjaran(id: String) {
        viewModelScope.launch {
            academicRepository.activateTahunAjaran(id)
            notifyMessage(true, "Tahun ajaran aktif diperbarui.")
        }
    }

    fun saveSemester(id: String?, nama: String, aktif: Boolean, onDone: () -> Unit) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.saveSemester(id, nama, aktif, actor)
                .onSuccess { notifyMessage(true, "Semester disimpan."); onDone() }
                .onFailure { notifyMessage(false, it.message ?: "Gagal menyimpan semester.") }
        }
    }

    fun activateSemester(id: String) {
        viewModelScope.launch {
            academicRepository.activateSemester(id)
            notifyMessage(true, "Semester aktif diperbarui.")
        }
    }

    // --- KELAS ---
    fun saveKelas(
        kelasId: String?,
        namaKelas: String,
        jurusan: String,
        tingkat: String,
        waliKelasId: String,
        onDone: () -> Unit
    ) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.saveKelas(kelasId, namaKelas, jurusan, tingkat, waliKelasId, actor)
                .onSuccess { notifyMessage(true, "Data kelas berhasil disimpan."); onDone() }
                .onFailure { notifyMessage(false, it.message ?: "Gagal menyimpan kelas.") }
        }
    }

    fun deleteKelas(kelasId: String) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.deleteKelas(kelasId, actor)
            notifyMessage(true, "Kelas berhasil dihapus.")
        }
    }

    // --- SISWA ---
    fun saveSiswa(
        siswaId: String?,
        nis: String,
        nama: String,
        jenisKelamin: String,
        kelasId: String,
        jurusan: String,
        tahunAjaran: String,
        uidAkun: String,
        onDone: () -> Unit
    ) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.saveSiswa(siswaId, nis, nama, jenisKelamin, kelasId, jurusan, tahunAjaran, uidAkun, actor)
                .onSuccess { notifyMessage(true, "Data siswa tersimpan."); onDone() }
                .onFailure { notifyMessage(false, it.message ?: "Gagal menyimpan data siswa.") }
        }
    }

    fun deleteSiswa(siswaId: String) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.deleteSiswa(siswaId, actor)
            notifyMessage(true, "Data siswa dihapus.")
        }
    }

    // --- MAPEL & PENGAMPU ---
    fun saveMapel(mapelId: String?, nama: String, kelompok: KelompokMapel, onDone: () -> Unit) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.saveMapel(mapelId, nama, kelompok, actor)
                .onSuccess { notifyMessage(true, "Mata pelajaran disimpan."); onDone() }
                .onFailure { notifyMessage(false, it.message ?: "Gagal menyimpan mata pelajaran.") }
        }
    }

    fun deleteMapel(mapelId: String) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.deleteMapel(mapelId, actor)
            notifyMessage(true, "Mata pelajaran dihapus.")
        }
    }

    fun saveGuruPengampu(guruUid: String, mapelId: String, kelasId: String, onDone: () -> Unit) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.saveGuruPengampu(guruUid, mapelId, kelasId, actor)
                .onSuccess { notifyMessage(true, "Penugasan guru ditambahkan."); onDone() }
                .onFailure { notifyMessage(false, it.message ?: "Gagal menyimpan penugasan.") }
        }
    }

    fun deleteGuruPengampu(id: String) {
        viewModelScope.launch {
            academicRepository.deleteGuruPengampu(id)
            notifyMessage(true, "Penugasan guru dihapus.")
        }
    }

    // --- NILAI ---
    fun saveNilai(
        nilaiId: String?,
        siswaId: String,
        mapelId: String,
        semester: String,
        tahunAjaran: String,
        skor: Double,
        nilaiAsesmen: Double,
        onDone: () -> Unit
    ) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.saveNilai(nilaiId, siswaId, mapelId, semester, tahunAjaran, skor, nilaiAsesmen, actor)
                .onSuccess { notifyMessage(true, "Nilai akademik berhasil disimpan."); onDone() }
                .onFailure { notifyMessage(false, it.message ?: "Gagal menyimpan nilai.") }
        }
    }

    fun deleteNilai(nilaiId: String) {
        val actor = currentUserOrNull() ?: return
        viewModelScope.launch {
            academicRepository.deleteNilai(nilaiId, actor)
            notifyMessage(true, "Entri nilai dihapus.")
        }
    }

    // --- K-MEANS CLUSTERING ---
    fun runClustering(
        tahunAjaran: String,
        semester: String,
        tingkat: String,
        kelasIdFilter: String?,
        normalisasiMinMax: Boolean,
        onCompleted: (String) -> Unit
    ) {
        val actor = currentUserOrNull() ?: return
        val role = UserRole.fromString(actor.role)
        if (role != UserRole.ADMIN && role != UserRole.WALI_KELAS) {
            notifyMessage(false, "Hanya Admin atau Wali Kelas yang dapat menjalankan clustering.")
            return
        }
        val snapshot = appData.value
        viewModelScope.launch {
            _isBusy.value = true
            val res = clusteringRepository.executeAndSaveClustering(
                tahunAjaran = tahunAjaran,
                semester = semester,
                tingkat = tingkat,
                kelasIdFilter = kelasIdFilter,
                normalisasiMinMax = normalisasiMinMax,
                allSiswa = snapshot.siswaList,
                allKelas = snapshot.kelasList,
                allMapel = snapshot.mapelList,
                actor = actor
            )
            _isBusy.value = false
            res.onSuccess { (sesi, _) ->
                _selectedSesiId.value = sesi.sesiId
                notifyMessage(true, "K-Means Clustering selesai (${sesi.jumlahIterasi} iterasi, ${sesi.jumlahSiswa} siswa).")
                onCompleted(sesi.sesiId)
            }.onFailure {
                notifyMessage(false, it.message ?: "Proses K-Means gagal.")
            }
        }
    }
}

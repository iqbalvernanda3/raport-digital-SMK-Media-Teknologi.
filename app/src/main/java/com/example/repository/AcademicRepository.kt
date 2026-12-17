package com.example.repository

import com.example.data.RaportDao
import com.example.model.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class AcademicRepository(private val dao: RaportDao) {
    val usersFlow: Flow<List<UserEntity>> = dao.observeAllUsers()
    val jurusanFlow: Flow<List<JurusanEntity>> = dao.observeJurusan()
    val tahunAjaranFlow: Flow<List<TahunAjaranEntity>> = dao.observeTahunAjaran()
    val semesterFlow: Flow<List<SemesterEntity>> = dao.observeSemester()
    val kelasFlow: Flow<List<KelasEntity>> = dao.observeKelas()
    val siswaFlow: Flow<List<SiswaEntity>> = dao.observeSiswa()
    val mapelFlow: Flow<List<MataPelajaranEntity>> = dao.observeMataPelajaran()
    val guruPengampuFlow: Flow<List<GuruPengampuEntity>> = dao.observeGuruPengampu()
    val nilaiFlow: Flow<List<NilaiEntity>> = dao.observeAllNilai()
    val aktivitasFlow: Flow<List<AktivitasEntity>> = dao.observeAktivitas()

    fun observeSiswaByUid(uid: String): Flow<SiswaEntity?> = dao.observeSiswaByUid(uid)
    fun observeNilaiBySiswa(siswaId: String): Flow<List<NilaiEntity>> = dao.observeNilaiBySiswa(siswaId)

    // --- JURUSAN ---
    suspend fun saveJurusan(jurusanId: String?, kode: String, nama: String, actor: UserEntity): Result<Unit> {
        val cleanKode = kode.trim().uppercase()
        val cleanNama = nama.trim()
        if (cleanKode.isEmpty() || cleanNama.isEmpty()) {
            return Result.failure(IllegalArgumentException("Kode dan nama jurusan wajib diisi."))
        }
        dao.upsertJurusan(
            JurusanEntity(
                jurusanId = jurusanId ?: "jur_${UUID.randomUUID().toString().take(8)}",
                kode = cleanKode,
                nama = cleanNama
            )
        )
        log(actor, "Manajemen Jurusan", "Menyimpan jurusan $cleanKode - $cleanNama.")
        return Result.success(Unit)
    }

    suspend fun deleteJurusan(id: String, actor: UserEntity) {
        dao.deleteJurusanById(id)
        log(actor, "Hapus Jurusan", "Menghapus data jurusan.")
    }

    // --- TAHUN AJARAN & SEMESTER ---
    suspend fun saveTahunAjaran(id: String?, nama: String, setAktif: Boolean, actor: UserEntity): Result<Unit> {
        val clean = nama.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Tahun ajaran wajib diisi."))
        val targetId = id ?: "ta_${UUID.randomUUID().toString().take(8)}"
        dao.upsertTahunAjaran(TahunAjaranEntity(targetId, clean, setAktif))
        if (setAktif) dao.setActiveTahunAjaran(targetId)
        log(actor, "Tahun Ajaran", "Menyimpan tahun ajaran $clean.")
        return Result.success(Unit)
    }

    suspend fun activateTahunAjaran(id: String) = dao.setActiveTahunAjaran(id)
    suspend fun deleteTahunAjaran(id: String) = dao.deleteTahunAjaranById(id)

    suspend fun saveSemester(id: String?, nama: String, setAktif: Boolean, actor: UserEntity): Result<Unit> {
        val clean = nama.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Nama semester wajib diisi."))
        val targetId = id ?: "sem_${UUID.randomUUID().toString().take(8)}"
        dao.upsertSemester(SemesterEntity(targetId, clean, setAktif))
        if (setAktif) dao.setActiveSemester(targetId)
        log(actor, "Semester Akademik", "Menyimpan semester $clean.")
        return Result.success(Unit)
    }

    suspend fun activateSemester(id: String) = dao.setActiveSemester(id)
    suspend fun deleteSemester(id: String) = dao.deleteSemesterById(id)

    // --- KELAS ---
    suspend fun saveKelas(
        kelasId: String?,
        namaKelas: String,
        jurusan: String,
        tingkat: String,
        waliKelasId: String,
        actor: UserEntity
    ): Result<Unit> {
        val cleanNama = namaKelas.trim()
        if (cleanNama.isEmpty() || jurusan.isBlank() || tingkat.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama kelas, jurusan, dan tingkat wajib diisi."))
        }
        dao.upsertKelas(
            KelasEntity(
                kelasId = kelasId ?: "kls_${UUID.randomUUID().toString().take(8)}",
                namaKelas = cleanNama,
                jurusan = jurusan.trim(),
                tingkat = tingkat.trim(),
                waliKelasId = waliKelasId.trim()
            )
        )
        log(actor, "Manajemen Kelas", "Menyimpan kelas $cleanNama ($tingkat - $jurusan).")
        return Result.success(Unit)
    }

    suspend fun deleteKelas(kelasId: String, actor: UserEntity) {
        dao.deleteKelasById(kelasId)
        log(actor, "Hapus Kelas", "Menghapus data kelas.")
    }

    // --- SISWA ---
    suspend fun saveSiswa(
        siswaId: String?,
        nis: String,
        nama: String,
        jenisKelamin: String,
        kelasId: String,
        jurusan: String,
        tahunAjaran: String,
        uidAkun: String,
        actor: UserEntity
    ): Result<Unit> {
        val cleanNis = nis.trim()
        val cleanNama = nama.trim()
        if (cleanNis.isEmpty() || cleanNama.isEmpty() || kelasId.isBlank()) {
            return Result.failure(IllegalArgumentException("NIS, nama lengkap, dan kelas wajib diisi."))
        }
        val targetId = siswaId ?: "sis_${UUID.randomUUID().toString().take(8)}"
        if (dao.findSiswaByNisExcept(cleanNis, targetId) != null) {
            return Result.failure(IllegalArgumentException("NIS $cleanNis sudah terdaftar."))
        }
        dao.upsertSiswa(
            SiswaEntity(
                siswaId = targetId,
                nis = cleanNis,
                nama = cleanNama,
                jenisKelamin = jenisKelamin,
                kelasId = kelasId,
                jurusan = jurusan,
                tahunAjaran = tahunAjaran,
                uidAkun = uidAkun
            )
        )
        log(actor, "Data Siswa", "Menyimpan data siswa $cleanNama (NIS $cleanNis).")
        return Result.success(Unit)
    }

    suspend fun deleteSiswa(siswaId: String, actor: UserEntity) {
        dao.deleteSiswaById(siswaId)
        log(actor, "Hapus Data Siswa", "Menghapus data siswa ID $siswaId.")
    }

    // --- MATA PELAJARAN & PENGAMPU ---
    suspend fun saveMapel(mapelId: String?, nama: String, kelompok: KelompokMapel, actor: UserEntity): Result<Unit> {
        val cleanNama = nama.trim()
        if (cleanNama.isEmpty()) {
            return Result.failure(IllegalArgumentException("Nama mata pelajaran wajib diisi."))
        }
        dao.upsertMataPelajaran(
            MataPelajaranEntity(
                mapelId = mapelId ?: "mpl_${UUID.randomUUID().toString().take(8)}",
                nama = cleanNama,
                kelompok = kelompok.dbValue
            )
        )
        log(actor, "Mata Pelajaran", "Menyimpan mata pelajaran $cleanNama (${kelompok.displayName}).")
        return Result.success(Unit)
    }

    suspend fun deleteMapel(mapelId: String, actor: UserEntity) {
        dao.deleteMataPelajaranById(mapelId)
        log(actor, "Hapus Mata Pelajaran", "Menghapus mata pelajaran.")
    }

    suspend fun saveGuruPengampu(guruUid: String, mapelId: String, kelasId: String, actor: UserEntity): Result<Unit> {
        if (guruUid.isBlank() || mapelId.isBlank() || kelasId.isBlank()) {
            return Result.failure(IllegalArgumentException("Pilih guru, mata pelajaran, dan kelas."))
        }
        dao.upsertGuruPengampu(
            GuruPengampuEntity(
                id = "gp_${guruUid}_${mapelId}_${kelasId}",
                guruUid = guruUid,
                mapelId = mapelId,
                kelasId = kelasId
            )
        )
        log(actor, "Penugasan Guru", "Menambahkan penugasan mengajar guru.")
        return Result.success(Unit)
    }

    suspend fun deleteGuruPengampu(id: String) = dao.deleteGuruPengampuById(id)

    // --- NILAI AKADEMIK ---
    suspend fun saveNilai(
        nilaiId: String?,
        siswaId: String,
        mapelId: String,
        semester: String,
        tahunAjaran: String,
        skor: Double,
        nilaiAsesmen: Double,
        actor: UserEntity
    ): Result<Unit> {
        if (siswaId.isBlank() || mapelId.isBlank() || semester.isBlank() || tahunAjaran.isBlank()) {
            return Result.failure(IllegalArgumentException("Siswa, mata pelajaran, semester, dan tahun ajaran wajib dipilih."))
        }
        if (skor.isNaN() || skor < 0.0 || skor > 100.0) {
            return Result.failure(IllegalArgumentException("Skor nilai mata pelajaran harus berada pada rentang 0 - 100."))
        }
        if (nilaiAsesmen.isNaN() || nilaiAsesmen < 0.0 || nilaiAsesmen > 100.0) {
            return Result.failure(IllegalArgumentException("Nilai asesmen akhir semester harus berada pada rentang 0 - 100."))
        }
        dao.upsertNilai(
            NilaiEntity(
                nilaiId = nilaiId ?: "nil_${UUID.randomUUID().toString().take(8)}",
                siswaId = siswaId,
                mapelId = mapelId,
                semester = semester,
                tahunAjaran = tahunAjaran,
                skor = skor,
                nilaiAsesmen = nilaiAsesmen,
                diinputOleh = actor.uid,
                updatedAt = System.currentTimeMillis()
            )
        )
        log(actor, "Input Nilai Akademik", "${actor.nama} menyimpan nilai ($semester $tahunAjaran).")
        return Result.success(Unit)
    }

    suspend fun deleteNilai(nilaiId: String, actor: UserEntity) {
        dao.deleteNilaiById(nilaiId)
        log(actor, "Hapus Nilai", "Menghapus entri nilai akademik.")
    }

    private suspend fun log(actor: UserEntity, judul: String, deskripsi: String) {
        dao.insertAktivitas(
            AktivitasEntity(
                logId = "log_${UUID.randomUUID()}",
                judul = judul,
                deskripsi = deskripsi,
                olehNama = actor.nama,
                olehRole = actor.role
            )
        )
    }
}

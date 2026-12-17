package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RaportDao {
    // --- USERS ---
    @Query("SELECT * FROM users ORDER BY role ASC, nama ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    fun observeUserById(uid: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    suspend fun getUserById(uid: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:identifier) OR LOWER(email) = LOWER(:identifier) LIMIT 1")
    suspend fun findUserByUsernameOrEmail(identifier: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) AND uid != :excludeUid LIMIT 1")
    suspend fun findUserByUsernameExcept(username: String, excludeUid: String): UserEntity?

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) AND uid != :excludeUid LIMIT 1")
    suspend fun findUserByEmailExcept(email: String, excludeUid: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUsers(users: List<UserEntity>)

    @Query("DELETE FROM users WHERE uid = :uid")
    suspend fun deleteUserById(uid: String)

    // --- JURUSAN ---
    @Query("SELECT * FROM jurusan ORDER BY kode ASC")
    fun observeJurusan(): Flow<List<JurusanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJurusan(jurusan: JurusanEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertJurusanList(list: List<JurusanEntity>)

    @Query("DELETE FROM jurusan WHERE jurusanId = :id")
    suspend fun deleteJurusanById(id: String)

    // --- TAHUN AJARAN & SEMESTER ---
    @Query("SELECT * FROM tahun_ajaran ORDER BY nama DESC")
    fun observeTahunAjaran(): Flow<List<TahunAjaranEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTahunAjaran(tahun: TahunAjaranEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTahunAjaranList(list: List<TahunAjaranEntity>)

    @Query("UPDATE tahun_ajaran SET aktif = CASE WHEN tahunId = :aktifId THEN 1 ELSE 0 END")
    suspend fun setActiveTahunAjaran(aktifId: String)

    @Query("DELETE FROM tahun_ajaran WHERE tahunId = :id")
    suspend fun deleteTahunAjaranById(id: String)

    @Query("SELECT * FROM semester ORDER BY nama ASC")
    fun observeSemester(): Flow<List<SemesterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSemester(semester: SemesterEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSemesterList(list: List<SemesterEntity>)

    @Query("UPDATE semester SET aktif = CASE WHEN semesterId = :aktifId THEN 1 ELSE 0 END")
    suspend fun setActiveSemester(aktifId: String)

    @Query("DELETE FROM semester WHERE semesterId = :id")
    suspend fun deleteSemesterById(id: String)

    // --- KELAS ---
    @Query("SELECT * FROM kelas ORDER BY tingkat ASC, namaKelas ASC")
    fun observeKelas(): Flow<List<KelasEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKelas(kelas: KelasEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKelasList(list: List<KelasEntity>)

    @Query("DELETE FROM kelas WHERE kelasId = :kelasId")
    suspend fun deleteKelasById(kelasId: String)

    // --- SISWA ---
    @Query("SELECT * FROM siswa ORDER BY nama ASC")
    fun observeSiswa(): Flow<List<SiswaEntity>>

    @Query("SELECT * FROM siswa WHERE uidAkun = :uid LIMIT 1")
    fun observeSiswaByUid(uid: String): Flow<SiswaEntity?>

    @Query("SELECT * FROM siswa WHERE LOWER(nis) = LOWER(:nis) AND siswaId != :excludeId LIMIT 1")
    suspend fun findSiswaByNisExcept(nis: String, excludeId: String): SiswaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSiswa(siswa: SiswaEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSiswaList(list: List<SiswaEntity>)

    @Query("DELETE FROM siswa WHERE siswaId = :siswaId")
    suspend fun deleteSiswaById(siswaId: String)

    // --- MATA PELAJARAN & GURU PENGAMPU ---
    @Query("SELECT * FROM mata_pelajaran ORDER BY kelompok ASC, nama ASC")
    fun observeMataPelajaran(): Flow<List<MataPelajaranEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMataPelajaran(mapel: MataPelajaranEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMataPelajaranList(list: List<MataPelajaranEntity>)

    @Query("DELETE FROM mata_pelajaran WHERE mapelId = :mapelId")
    suspend fun deleteMataPelajaranById(mapelId: String)

    @Query("SELECT * FROM guru_pengampu")
    fun observeGuruPengampu(): Flow<List<GuruPengampuEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGuruPengampu(assignment: GuruPengampuEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGuruPengampuList(list: List<GuruPengampuEntity>)

    @Query("DELETE FROM guru_pengampu WHERE id = :id")
    suspend fun deleteGuruPengampuById(id: String)

    // --- NILAI ---
    @Query("SELECT * FROM nilai ORDER BY updatedAt DESC")
    fun observeAllNilai(): Flow<List<NilaiEntity>>

    @Query("SELECT * FROM nilai WHERE siswaId = :siswaId ORDER BY tahunAjaran DESC, semester ASC")
    fun observeNilaiBySiswa(siswaId: String): Flow<List<NilaiEntity>>

    @Query("SELECT * FROM nilai WHERE semester = :semester AND tahunAjaran = :tahunAjaran")
    suspend fun getNilaiByPeriode(semester: String, tahunAjaran: String): List<NilaiEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNilai(nilai: NilaiEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNilaiList(list: List<NilaiEntity>)

    @Query("DELETE FROM nilai WHERE nilaiId = :nilaiId")
    suspend fun deleteNilaiById(nilaiId: String)

    // --- CLUSTERING ---
    @Query("SELECT * FROM sesi_clustering ORDER BY tanggal DESC")
    fun observeSesiClustering(): Flow<List<SesiClusteringEntity>>

    @Query("SELECT * FROM hasil_clustering WHERE sesiId = :sesiId ORDER BY clusterId ASC, namaSiswa ASC")
    fun observeHasilBySesi(sesiId: String): Flow<List<HasilClusteringEntity>>

    @Query("SELECT * FROM hasil_clustering ORDER BY sesiId DESC")
    fun observeAllHasil(): Flow<List<HasilClusteringEntity>>

    @Query("SELECT * FROM centroid_clustering WHERE sesiId = :sesiId ORDER BY clusterId ASC")
    fun observeCentroidsBySesi(sesiId: String): Flow<List<CentroidClusteringEntity>>

    @Query("SELECT * FROM centroid_clustering")
    fun observeAllCentroids(): Flow<List<CentroidClusteringEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSesiClustering(sesi: SesiClusteringEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHasilClusteringList(list: List<HasilClusteringEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCentroidClusteringList(list: List<CentroidClusteringEntity>)

    // --- AKTIVITAS LOG ---
    @Query("SELECT * FROM aktivitas_log ORDER BY timestamp DESC LIMIT 20")
    fun observeAktivitas(): Flow<List<AktivitasEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAktivitas(log: AktivitasEntity)
}

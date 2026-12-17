package com.example.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(value = ["username"], unique = true),
        Index(value = ["email"], unique = true)
    ]
)
data class UserEntity(
    @PrimaryKey val uid: String,
    val nama: String,
    val username: String,
    val email: String,
    val role: String,
    val passwordHash: String,
    val statusAktif: Boolean = true,
    val emailTerverifikasi: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "jurusan")
data class JurusanEntity(
    @PrimaryKey val jurusanId: String,
    val kode: String,
    val nama: String
)

@Entity(tableName = "tahun_ajaran")
data class TahunAjaranEntity(
    @PrimaryKey val tahunId: String,
    val nama: String,
    val aktif: Boolean = false
)

@Entity(tableName = "semester")
data class SemesterEntity(
    @PrimaryKey val semesterId: String,
    val nama: String, // "Ganjil" / "Genap"
    val aktif: Boolean = false
)

@Entity(tableName = "kelas")
data class KelasEntity(
    @PrimaryKey val kelasId: String,
    val namaKelas: String,
    val jurusan: String,
    val tingkat: String, // "X", "XI", "XII"
    val waliKelasId: String = ""
)

@Entity(
    tableName = "siswa",
    indices = [Index(value = ["nis"], unique = true)]
)
data class SiswaEntity(
    @PrimaryKey val siswaId: String,
    val nis: String,
    val nama: String,
    val jenisKelamin: String, // "Laki-laki" / "Perempuan"
    val kelasId: String,
    val jurusan: String,
    val tahunAjaran: String,
    val uidAkun: String = ""
)

@Entity(tableName = "mata_pelajaran")
data class MataPelajaranEntity(
    @PrimaryKey val mapelId: String,
    val nama: String,
    val kelompok: String // "umum" / "kejuruan"
)

@Entity(tableName = "guru_pengampu")
data class GuruPengampuEntity(
    @PrimaryKey val id: String,
    val guruUid: String,
    val mapelId: String,
    val kelasId: String
)

@Entity(
    tableName = "nilai",
    indices = [
        Index(value = ["siswaId", "mapelId", "semester", "tahunAjaran"])
    ]
)
data class NilaiEntity(
    @PrimaryKey val nilaiId: String,
    val siswaId: String,
    val mapelId: String,
    val semester: String,
    val tahunAjaran: String,
    val skor: Double, // Nilai rata-rata mapel (0-100)
    val nilaiAsesmen: Double, // Nilai Asesmen Akhir Semester (0-100)
    val diinputOleh: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sesi_clustering")
data class SesiClusteringEntity(
    @PrimaryKey val sesiId: String,
    val tahunAjaran: String,
    val semester: String,
    val tingkat: String, // "Semua" atau "X" / "XI" / "XII"
    val jumlahK: Int = 3,
    val jumlahSiswa: Int,
    val jumlahIterasi: Int,
    val sse: Double,
    val silhouette: Double?,
    val normalisasiMinMax: Boolean = false,
    val tanggal: Long = System.currentTimeMillis(),
    val dibuatOleh: String,
    val dibuatOlehNama: String
)

@Entity(
    tableName = "hasil_clustering",
    indices = [Index(value = ["sesiId"]), Index(value = ["siswaId"])]
)
data class HasilClusteringEntity(
    @PrimaryKey val hasilId: String,
    val sesiId: String,
    val siswaId: String,
    val nis: String,
    val namaSiswa: String,
    val namaKelas: String,
    val clusterId: Int,
    val label: String, // "Tinggi", "Sedang", "Rendah"
    val rataUmum: Double,
    val rataKejuruan: Double,
    val rataAsesmen: Double,
    val jarakCentroid: Double
)

@Entity(
    tableName = "centroid_clustering",
    indices = [Index(value = ["sesiId"])]
)
data class CentroidClusteringEntity(
    @PrimaryKey val centroidId: String,
    val sesiId: String,
    val clusterId: Int,
    val label: String,
    val centroidUmum: Double,
    val centroidKejuruan: Double,
    val centroidAsesmen: Double,
    val jumlahAnggota: Int
)

@Entity(tableName = "aktivitas_log")
data class AktivitasEntity(
    @PrimaryKey val logId: String,
    val judul: String,
    val deskripsi: String,
    val olehNama: String,
    val olehRole: String,
    val timestamp: Long = System.currentTimeMillis()
)

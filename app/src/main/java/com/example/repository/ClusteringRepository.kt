package com.example.repository

import com.example.algorithm.KMeansClusteringEngine
import com.example.algorithm.KMeansResult
import com.example.data.RaportDao
import com.example.model.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ClusteringRepository(private val dao: RaportDao) {
    val sesiListFlow: Flow<List<SesiClusteringEntity>> = dao.observeSesiClustering()
    val allHasilFlow: Flow<List<HasilClusteringEntity>> = dao.observeAllHasil()
    val allCentroidsFlow: Flow<List<CentroidClusteringEntity>> = dao.observeAllCentroids()

    fun observeHasilBySesi(sesiId: String): Flow<List<HasilClusteringEntity>> = dao.observeHasilBySesi(sesiId)
    fun observeCentroidsBySesi(sesiId: String): Flow<List<CentroidClusteringEntity>> = dao.observeCentroidsBySesi(sesiId)

    suspend fun executeAndSaveClustering(
        tahunAjaran: String,
        semester: String,
        tingkat: String,
        kelasIdFilter: String?,
        normalisasiMinMax: Boolean,
        allSiswa: List<SiswaEntity>,
        allKelas: List<KelasEntity>,
        allMapel: List<MataPelajaranEntity>,
        actor: UserEntity
    ): Result<Pair<SesiClusteringEntity, KMeansResult>> {
        val nilaiList = dao.getNilaiByPeriode(semester, tahunAjaran)
        val filteredSiswa = allSiswa.filter { siswa ->
            val kelas = allKelas.find { it.kelasId == siswa.kelasId }
            val matchTingkat = tingkat == "Semua" || kelas?.tingkat == tingkat
            val matchKelas = kelasIdFilter.isNullOrBlank() || siswa.kelasId == kelasIdFilter
            matchTingkat && matchKelas
        }

        val preprocessing = KMeansClusteringEngine.prepareDataset(
            siswaList = filteredSiswa,
            kelasList = allKelas,
            mapelList = allMapel,
            nilaiList = nilaiList
        )

        if (preprocessing.validPoints.size < 3) {
            return Result.failure(
                IllegalStateException(
                    "Minimal 3 siswa dengan data nilai lengkap (Umum, Kejuruan, dan Asesmen Akhir Semester 0-100) dibutuhkan. Saat ini tersedia ${preprocessing.validPoints.size} siswa valid (${preprocessing.excludedCount} siswa dilewati karena data belum lengkap)."
                )
            )
        }

        val result = KMeansClusteringEngine.runKMeans(
            points = preprocessing.validPoints,
            k = 3,
            normalizeMinMax = normalisasiMinMax
        )

        val sesiId = "sesi_${UUID.randomUUID().toString().take(8)}"
        val tingkatLabel = if (!kelasIdFilter.isNullOrBlank()) {
            allKelas.find { it.kelasId == kelasIdFilter }?.namaKelas ?: tingkat
        } else {
            tingkat
        }

        val sesi = SesiClusteringEntity(
            sesiId = sesiId,
            tahunAjaran = tahunAjaran,
            semester = semester,
            tingkat = tingkatLabel,
            jumlahK = 3,
            jumlahSiswa = result.assignments.size,
            jumlahIterasi = result.iterations,
            sse = result.sse,
            silhouette = result.silhouetteScore,
            normalisasiMinMax = normalisasiMinMax,
            tanggal = System.currentTimeMillis(),
            dibuatOleh = actor.uid,
            dibuatOlehNama = actor.nama
        )

        val hasilEntities = result.assignments.map { a ->
            HasilClusteringEntity(
                hasilId = "hsl_${sesiId}_${a.point.siswaId}",
                sesiId = sesiId,
                siswaId = a.point.siswaId,
                nis = a.point.nis,
                namaSiswa = a.point.namaSiswa,
                namaKelas = a.point.namaKelas,
                clusterId = a.clusterId,
                label = a.label.label,
                rataUmum = a.point.rataUmum,
                rataKejuruan = a.point.rataKejuruan,
                rataAsesmen = a.point.rataAsesmen,
                jarakCentroid = a.distanceToCentroid
            )
        }

        val centroidEntities = result.finalCentroids.map { c ->
            CentroidClusteringEntity(
                centroidId = "ctr_${sesiId}_${c.clusterId}",
                sesiId = sesiId,
                clusterId = c.clusterId,
                label = c.label.label,
                centroidUmum = c.umum,
                centroidKejuruan = c.kejuruan,
                centroidAsesmen = c.asesmen,
                jumlahAnggota = c.memberCount
            )
        }

        dao.insertSesiClustering(sesi)
        dao.insertHasilClusteringList(hasilEntities)
        dao.insertCentroidClusteringList(centroidEntities)
        dao.insertAktivitas(
            AktivitasEntity(
                logId = "log_${UUID.randomUUID()}",
                judul = "Proses K-Means Clustering",
                deskripsi = "${actor.nama} menjalankan K-Means ($semester $tahunAjaran, Tingkat $tingkatLabel) untuk ${sesi.jumlahSiswa} siswa (${sesi.jumlahIterasi} iterasi, SSE ${"%.2f".format(sesi.sse)}).",
                olehNama = actor.nama,
                olehRole = actor.role
            )
        )

        return Result.success(sesi to result)
    }
}

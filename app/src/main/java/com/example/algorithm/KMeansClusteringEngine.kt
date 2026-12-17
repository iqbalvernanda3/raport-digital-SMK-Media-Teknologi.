package com.example.algorithm

import com.example.model.ClusterLabel
import com.example.model.KelasEntity
import com.example.model.KelompokMapel
import com.example.model.MataPelajaranEntity
import com.example.model.NilaiEntity
import com.example.model.SiswaEntity
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

data class StudentFeaturePoint(
    val siswaId: String,
    val nis: String,
    val namaSiswa: String,
    val namaKelas: String,
    val rataUmum: Double,
    val rataKejuruan: Double,
    val rataAsesmen: Double
) {
    val compositeMean: Double get() = (rataUmum + rataKejuruan + rataAsesmen) / 3.0
    fun toArray(): DoubleArray = doubleArrayOf(rataUmum, rataKejuruan, rataAsesmen)
}

data class DatasetPreparationResult(
    val validPoints: List<StudentFeaturePoint>,
    val excludedCount: Int,
    val excludedReasons: List<String>
)

data class IterationLog(
    val iteration: Int,
    val centroids: List<DoubleArray>,
    val maxCentroidShift: Double,
    val membershipChanged: Boolean
)

data class FinalCentroid(
    val clusterId: Int,
    val label: ClusterLabel,
    val umum: Double,
    val kejuruan: Double,
    val asesmen: Double,
    val memberCount: Int
) {
    val compositeMean: Double get() = (umum + kejuruan + asesmen) / 3.0
}

data class StudentClusterAssignment(
    val point: StudentFeaturePoint,
    val clusterId: Int,
    val label: ClusterLabel,
    val distanceToCentroid: Double
)

data class KMeansResult(
    val assignments: List<StudentClusterAssignment>,
    val finalCentroids: List<FinalCentroid>,
    val iterations: Int,
    val sse: Double,
    val silhouetteScore: Double?,
    val iterationLogs: List<IterationLog>,
    val normalized: Boolean
)

object KMeansClusteringEngine {

    private const val EPSILON = 1e-6
    private const val MAX_ITERATIONS = 100

    /**
     * Tahap 1-3: Seleksi data siswa, praproses rata-rata Umum/Kejuruan/AAS, dan pemeriksaan kelengkapan.
     */
    fun prepareDataset(
        siswaList: List<SiswaEntity>,
        kelasList: List<KelasEntity>,
        mapelList: List<MataPelajaranEntity>,
        nilaiList: List<NilaiEntity>
    ): DatasetPreparationResult {
        val mapelGroupMap = mapelList.associateBy({ it.mapelId }, { KelompokMapel.fromString(it.kelompok) })
        val kelasMap = kelasList.associateBy { it.kelasId }

        val validPoints = mutableListOf<StudentFeaturePoint>()
        val excludedReasons = mutableListOf<String>()

        for (siswa in siswaList.sortedBy { it.nis }) {
            val studentGrades = nilaiList.filter { it.siswaId == siswa.siswaId }
            if (studentGrades.isEmpty()) {
                excludedReasons += "${siswa.nama} (${siswa.nis}): belum memiliki data nilai pada periode ini."
                continue
            }

            val hasInvalidScore = studentGrades.any {
                it.skor.isNaN() || it.nilaiAsesmen.isNaN() ||
                    it.skor < 0.0 || it.skor > 100.0 ||
                    it.nilaiAsesmen < 0.0 || it.nilaiAsesmen > 100.0
            }
            if (hasInvalidScore) {
                excludedReasons += "${siswa.nama} (${siswa.nis}): terdapat skor tidak valid di luar rentang 0-100."
                continue
            }

            val umumScores = studentGrades.filter { mapelGroupMap[it.mapelId] == KelompokMapel.UMUM }.map { it.skor }
            val kejuruanScores = studentGrades.filter { mapelGroupMap[it.mapelId] == KelompokMapel.KEJURUAN }.map { it.skor }
            val asesmenScores = studentGrades.map { it.nilaiAsesmen }

            if (umumScores.isEmpty() || kejuruanScores.isEmpty() || asesmenScores.isEmpty()) {
                excludedReasons += "${siswa.nama} (${siswa.nis}): nilai mata pelajaran Umum atau Kejuruan belum lengkap."
                continue
            }

            val kelasName = kelasMap[siswa.kelasId]?.namaKelas ?: "-"
            validPoints += StudentFeaturePoint(
                siswaId = siswa.siswaId,
                nis = siswa.nis,
                namaSiswa = siswa.nama,
                namaKelas = kelasName,
                rataUmum = umumScores.average(),
                rataKejuruan = kejuruanScores.average(),
                rataAsesmen = asesmenScores.average()
            )
        }

        return DatasetPreparationResult(
            validPoints = validPoints,
            excludedCount = excludedReasons.size,
            excludedReasons = excludedReasons
        )
    }

    /**
     * Rumus Euclidean Distance: d(x, c) = sqrt(sum((xj - cj)^2))
     */
    fun euclideanDistance(x: DoubleArray, c: DoubleArray): Double {
        var sumSq = 0.0
        for (i in x.indices) {
            val diff = x[i] - c[i]
            sumSq += diff * diff
        }
        return sqrt(sumSq)
    }

    /**
     * Tahap 4-11: Menjalankan K-Means Clustering (K = 3) secara deterministik.
     */
    fun runKMeans(
        points: List<StudentFeaturePoint>,
        k: Int = 3,
        normalizeMinMax: Boolean = false
    ): KMeansResult {
        require(points.size >= k) { "Jumlah siswa valid (${points.size}) harus minimal sama dengan jumlah cluster ($k)." }

        val rawVectors = points.map { it.toArray() }
        val minVals = DoubleArray(3) { d -> rawVectors.minOf { it[d] } }
        val maxVals = DoubleArray(3) { d -> rawVectors.maxOf { it[d] } }

        val workVectors = if (normalizeMinMax) {
            rawVectors.map { v ->
                DoubleArray(3) { d ->
                    val range = maxVals[d] - minVals[d]
                    if (range < 1e-9) 0.5 else (v[d] - minVals[d]) / range
                }
            }
        } else {
            rawVectors
        }

        // Penentuan centroid awal secara konsisten & deterministik:
        // Urutkan berdasarkan rata-rata komposit (tie-break NIS) lalu pilih representatif tertinggi, median, terendah.
        val sortedIndices = points.indices.sortedWith(
            compareBy<Int>({ points[it].compositeMean }, { points[it].nis })
        )
        val seedIndices = listOf(
            sortedIndices.last(),                // Kandidat Tinggi
            sortedIndices[sortedIndices.size / 2], // Kandidat Sedang
            sortedIndices.first()                // Kandidat Rendah
        )
        var centroids = seedIndices.map { idx -> workVectors[idx].copyOf() }

        var assignments = IntArray(points.size) { -1 }
        val logs = mutableListOf<IterationLog>()
        var iteration = 0

        while (iteration < MAX_ITERATIONS) {
            iteration++
            val newAssignments = IntArray(points.size)
            var membershipChanged = false

            // Langkah 7 & 8: Hitung Euclidean Distance dan tentukan cluster terdekat (tie-break konsisten indeks terkecil)
            for (i in workVectors.indices) {
                var bestCluster = 0
                var bestDist = euclideanDistance(workVectors[i], centroids[0])
                for (cIdx in 1 until k) {
                    val dist = euclideanDistance(workVectors[i], centroids[cIdx])
                    if (dist < bestDist - 1e-12) {
                        bestDist = dist
                        bestCluster = cIdx
                    }
                }
                newAssignments[i] = bestCluster
                if (newAssignments[i] != assignments[i]) {
                    membershipChanged = true
                }
            }
            assignments = newAssignments

            // Langkah 9: Hitung centroid baru
            val newCentroids = List(k) { cIdx ->
                val memberIndices = workVectors.indices.filter { assignments[it] == cIdx }
                if (memberIndices.isEmpty()) {
                    centroids[cIdx].copyOf()
                } else {
                    DoubleArray(3) { d ->
                        memberIndices.sumOf { workVectors[it][d] } / memberIndices.size.toDouble()
                    }
                }
            }

            val maxShift = (0 until k).maxOf { cIdx ->
                euclideanDistance(centroids[cIdx], newCentroids[cIdx])
            }
            centroids = newCentroids

            logs += IterationLog(
                iteration = iteration,
                centroids = centroids.map { it.copyOf() },
                maxCentroidShift = maxShift,
                membershipChanged = membershipChanged
            )

            // Langkah 10: Kondisi berhenti terpenuhi jika keanggotaan tidak berubah atau perpindahan centroid <= EPSILON
            if (!membershipChanged || maxShift <= EPSILON) {
                break
            }
        }

        // Transformasi balik centroid ke skala asli 0-100 jika menggunakan normalisasi Min-Max
        val displayCentroids = if (normalizeMinMax) {
            centroids.map { c ->
                DoubleArray(3) { d ->
                    val range = maxVals[d] - minVals[d]
                    if (range < 1e-9) minVals[d] else minVals[d] + c[d] * range
                }
            }
        } else {
            centroids
        }

        // Penentuan label Tinggi / Sedang / Rendah berdasarkan karakteristik nilai centroid akhir aktual
        val rankedClusterIds = (0 until k).sortedWith(
            compareByDescending<Int> { cIdx ->
                (displayCentroids[cIdx][0] + displayCentroids[cIdx][1] + displayCentroids[cIdx][2]) / 3.0
            }.thenBy { it }
        )
        val labelByClusterId = mapOf(
            rankedClusterIds[0] to ClusterLabel.TINGGI,
            rankedClusterIds[1] to ClusterLabel.SEDANG,
            rankedClusterIds[2] to ClusterLabel.RENDAH
        )

        val finalCentroids = (0 until k).map { cIdx ->
            val count = assignments.count { it == cIdx }
            FinalCentroid(
                clusterId = cIdx,
                label = labelByClusterId[cIdx] ?: ClusterLabel.SEDANG,
                umum = displayCentroids[cIdx][0],
                kejuruan = displayCentroids[cIdx][1],
                asesmen = displayCentroids[cIdx][2],
                memberCount = count
            )
        }.sortedBy {
            when (it.label) {
                ClusterLabel.TINGGI -> 0
                ClusterLabel.SEDANG -> 1
                ClusterLabel.RENDAH -> 2
            }
        }

        // Hitung jarak ke centroid (pada ruang kerja) & SSE (pada ruang skala asli atau ruang kerja)
        // Untuk konsistensi evaluasi K-Means, SSE dihitung dari kuadrat jarak ke centroid pada ruang fitur yang dihitung
        var sse = 0.0
        val studentAssignments = points.indices.map { i ->
            val cIdx = assignments[i]
            val distDisplay = euclideanDistance(rawVectors[i], displayCentroids[cIdx])
            val distWork = euclideanDistance(workVectors[i], centroids[cIdx])
            sse += distWork.pow(2.0)
            StudentClusterAssignment(
                point = points[i],
                clusterId = cIdx,
                label = labelByClusterId[cIdx] ?: ClusterLabel.SEDANG,
                distanceToCentroid = distDisplay
            )
        }

        val silhouette = calculateSilhouetteCoefficient(workVectors, assignments, k)

        return KMeansResult(
            assignments = studentAssignments,
            finalCentroids = finalCentroids,
            iterations = iteration,
            sse = sse,
            silhouetteScore = silhouette,
            iterationLogs = logs,
            normalized = normalizeMinMax
        )
    }

    /**
     * Menghitung rata-rata Silhouette Coefficient jika terdapat minimal 2 cluster non-kosong.
     */
    fun calculateSilhouetteCoefficient(
        vectors: List<DoubleArray>,
        assignments: IntArray,
        k: Int
    ): Double? {
        val nonEmptyClusters = (0 until k).filter { c -> assignments.any { it == c } }
        if (nonEmptyClusters.size < 2 || vectors.size < 3) return null

        var totalSilhouette = 0.0
        for (i in vectors.indices) {
            val myCluster = assignments[i]
            val sameClusterIndices = vectors.indices.filter { it != i && assignments[it] == myCluster }

            if (sameClusterIndices.isEmpty()) {
                // Cluster singleton memiliki s(i) = 0 sesuai definisi standar Rousseeuw
                continue
            }

            val a = sameClusterIndices.sumOf { j -> euclideanDistance(vectors[i], vectors[j]) } /
                sameClusterIndices.size.toDouble()

            var b = Double.MAX_VALUE
            for (otherCluster in nonEmptyClusters) {
                if (otherCluster == myCluster) continue
                val otherIndices = vectors.indices.filter { assignments[it] == otherCluster }
                if (otherIndices.isNotEmpty()) {
                    val avgDist = otherIndices.sumOf { j -> euclideanDistance(vectors[i], vectors[j]) } /
                        otherIndices.size.toDouble()
                    if (avgDist < b) b = avgDist
                }
            }

            val denom = max(a, b)
            val s = if (denom < 1e-12) 0.0 else (b - a) / denom
            totalSilhouette += s
        }

        return totalSilhouette / vectors.size.toDouble()
    }
}

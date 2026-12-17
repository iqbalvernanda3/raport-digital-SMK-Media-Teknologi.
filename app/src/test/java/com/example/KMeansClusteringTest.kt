package com.example

import com.example.algorithm.KMeansClusteringEngine
import com.example.algorithm.StudentFeaturePoint
import com.example.model.*
import com.example.utils.PasswordHasher
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.sqrt

class KMeansClusteringTest {

    @Test
    fun euclideanDistance_matchesManualFormula() {
        val a = doubleArrayOf(80.0, 90.0, 85.0)
        val b = doubleArrayOf(77.0, 86.0, 85.0)
        val expected = sqrt(9.0 + 16.0 + 0.0) // 5.0
        assertEquals(expected, KMeansClusteringEngine.euclideanDistance(a, b), 1e-9)
    }

    @Test
    fun kMeansClustering_groupsThreeTiersAndComputesMetrics() {
        val points = listOf(
            StudentFeaturePoint("s1", "101", "Andi", "XI RPL 1", 90.0, 92.0, 91.0),
            StudentFeaturePoint("s2", "102", "Citra", "XI RPL 1", 92.0, 94.0, 93.0),
            StudentFeaturePoint("s3", "103", "Bagus", "XI RPL 1", 78.0, 80.0, 77.0),
            StudentFeaturePoint("s4", "104", "Fitri", "XI RPL 1", 76.0, 79.0, 78.0),
            StudentFeaturePoint("s5", "105", "Eko", "XI RPL 1", 62.0, 64.0, 60.0),
            StudentFeaturePoint("s6", "106", "Gilang", "XI RPL 1", 64.0, 63.0, 62.0)
        )

        val result = KMeansClusteringEngine.runKMeans(points, k = 3, normalizeMinMax = false)

        assertEquals(3, result.finalCentroids.size)
        assertEquals(6, result.assignments.size)
        assertTrue(result.iterations >= 1)
        assertTrue(result.sse > 0.0)
        assertNotNull(result.silhouetteScore)
        assertTrue(result.silhouetteScore!! > 0.5)

        val labelById = result.assignments.associate { it.point.siswaId to it.label }
        assertEquals(ClusterLabel.TINGGI, labelById["s1"])
        assertEquals(ClusterLabel.TINGGI, labelById["s2"])
        assertEquals(ClusterLabel.SEDANG, labelById["s3"])
        assertEquals(ClusterLabel.SEDANG, labelById["s4"])
        assertEquals(ClusterLabel.RENDAH, labelById["s5"])
        assertEquals(ClusterLabel.RENDAH, labelById["s6"])

        val highCentroid = result.finalCentroids.first { it.label == ClusterLabel.TINGGI }
        assertEquals(91.0, highCentroid.umum, 1e-6)
        assertEquals(93.0, highCentroid.kejuruan, 1e-6)
        assertEquals(92.0, highCentroid.asesmen, 1e-6)
    }

    @Test
    fun prepareDataset_excludesIncompleteAndInvalidGrades() {
        val kelas = listOf(KelasEntity("k1", "XI RPL 1", "RPL", "XI"))
        val mapel = listOf(
            MataPelajaranEntity("m1", "Matematika", "umum"),
            MataPelajaranEntity("m2", "PBO", "kejuruan")
        )
        val siswa = listOf(
            SiswaEntity("s_valid", "01", "Siswa Valid", "L", "k1", "RPL", "2025/2026"),
            SiswaEntity("s_incomplete", "02", "Siswa Tidak Lengkap", "P", "k1", "RPL", "2025/2026"),
            SiswaEntity("s_invalid", "03", "Siswa Skor Invalid", "L", "k1", "RPL", "2025/2026")
        )
        val nilai = listOf(
            NilaiEntity("n1", "s_valid", "m1", "Ganjil", "2025/2026", 85.0, 86.0),
            NilaiEntity("n2", "s_valid", "m2", "Ganjil", "2025/2026", 90.0, 91.0),
            NilaiEntity("n3", "s_incomplete", "m1", "Ganjil", "2025/2026", 80.0, 80.0), // Kurang Kejuruan
            NilaiEntity("n4", "s_invalid", "m1", "Ganjil", "2025/2026", 105.0, 80.0), // > 100
            NilaiEntity("n5", "s_invalid", "m2", "Ganjil", "2025/2026", 80.0, 80.0)
        )

        val prep = KMeansClusteringEngine.prepareDataset(siswa, kelas, mapel, nilai)
        assertEquals(1, prep.validPoints.size)
        assertEquals("s_valid", prep.validPoints.first().siswaId)
        assertEquals(2, prep.excludedCount)
    }

    @Test
    fun passwordHasher_hashesWithSaltAndVerifiesCorrectly() {
        val h1 = PasswordHasher.hashPassword("Rahasia123")
        val h2 = PasswordHasher.hashPassword("Rahasia123")
        assertNotEquals(h1, h2) // Random salt makes hashes unique
        assertTrue(PasswordHasher.verifyPassword("Rahasia123", h1))
        assertFalse(PasswordHasher.verifyPassword("Salah123", h1))
    }
}

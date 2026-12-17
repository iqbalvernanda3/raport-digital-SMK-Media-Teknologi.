package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.DatabaseSeeder
import com.example.data.RaportDatabase
import com.example.model.UserRole
import com.example.repository.AcademicRepository
import com.example.repository.AuthRepository
import com.example.repository.ClusteringRepository
import com.example.utils.SessionManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: RaportDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, RaportDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Raport Digital", appName)
    }

    @Test
    fun `blackbox auth and clustering pipeline works end to end`() = runTest {
        val dao = db.raportDao()
        DatabaseSeeder.seedIfEmpty(dao)
        val authRepo = AuthRepository(dao, SessionManager(context))
        val academicRepo = AcademicRepository(dao)
        val clusteringRepo = ClusteringRepository(dao)

        // Login sebagai Admin
        val loginRes = authRepo.login("admin", "Admin123")
        assertTrue(loginRes.isSuccess)
        val admin = loginRes.getOrThrow()
        assertEquals(UserRole.ADMIN.dbValue, admin.role)

        // Ubah username & verifikasi tersimpan
        val updateUname = authRepo.updateUsername(admin.uid, "admin.smk")
        assertTrue(updateUname.isSuccess)
        assertEquals("admin.smk", dao.getUserById(admin.uid)?.username)

        // Ubah password dengan autentikasi ulang password lama
        val badPass = authRepo.changePassword(admin.uid, "Salah123", "Baru1234", "Baru1234")
        assertTrue(badPass.isFailure)
        val goodPass = authRepo.changePassword(admin.uid, "Admin123", "Baru1234", "Baru1234")
        assertTrue(goodPass.isSuccess)

        // Jalankan K-Means Clustering pada data seed
        val siswa = academicRepo.siswaFlow.first()
        val kelas = academicRepo.kelasFlow.first()
        val mapel = academicRepo.mapelFlow.first()

        val clusterRes = clusteringRepo.executeAndSaveClustering(
            tahunAjaran = "2025/2026",
            semester = "Ganjil",
            tingkat = "Semua",
            kelasIdFilter = null,
            normalisasiMinMax = false,
            allSiswa = siswa,
            allKelas = kelas,
            allMapel = mapel,
            actor = admin
        )
        assertTrue(clusterRes.isSuccess)
        val (sesi, kMeansResult) = clusterRes.getOrThrow()
        assertEquals(12, sesi.jumlahSiswa)
        assertEquals(3, kMeansResult.finalCentroids.size)
        assertTrue(sesi.sse > 0.0)
    }
}

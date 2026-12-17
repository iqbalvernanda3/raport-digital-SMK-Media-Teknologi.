package com.example.data

import com.example.model.*
import com.example.utils.PasswordHasher

object DatabaseSeeder {
    suspend fun seedIfEmpty(dao: RaportDao) {
        if (dao.countUsers() > 0) return

        val adminUser = UserEntity(
            uid = "usr_admin_01",
            nama = "Drs. Hendra Wijaya",
            username = "admin",
            email = "admin@smkmediateknologi.sch.id",
            role = UserRole.ADMIN.dbValue,
            passwordHash = PasswordHasher.hashPassword("Admin123"),
            statusAktif = true,
            emailTerverifikasi = true
        )
        val guruUser = UserEntity(
            uid = "usr_guru_01",
            nama = "Siti Rahmawati, S.Kom",
            username = "guru.rpl",
            email = "guru@smkmediateknologi.sch.id",
            role = UserRole.GURU.dbValue,
            passwordHash = PasswordHasher.hashPassword("Guru123"),
            statusAktif = true,
            emailTerverifikasi = true
        )
        val guruUser2 = UserEntity(
            uid = "usr_guru_02",
            nama = "Budi Santoso, S.Pd",
            username = "guru.umum",
            email = "budi@smkmediateknologi.sch.id",
            role = UserRole.GURU.dbValue,
            passwordHash = PasswordHasher.hashPassword("Guru123"),
            statusAktif = true,
            emailTerverifikasi = true
        )
        val waliUser = UserEntity(
            uid = "usr_wali_01",
            nama = "Rina Kusuma, M.Pd",
            username = "wali.xirpl1",
            email = "wali@smkmediateknologi.sch.id",
            role = UserRole.WALI_KELAS.dbValue,
            passwordHash = PasswordHasher.hashPassword("Wali123"),
            statusAktif = true,
            emailTerverifikasi = true
        )
        val siswaUser = UserEntity(
            uid = "usr_siswa_01",
            nama = "Andi Pratama",
            username = "andi.pratama",
            email = "andi@smkmediateknologi.sch.id",
            role = UserRole.SISWA.dbValue,
            passwordHash = PasswordHasher.hashPassword("Siswa123"),
            statusAktif = true,
            emailTerverifikasi = true
        )
        val siswaUser2 = UserEntity(
            uid = "usr_siswa_02",
            nama = "Citra Lestari",
            username = "citra.lestari",
            email = "citra@smkmediateknologi.sch.id",
            role = UserRole.SISWA.dbValue,
            passwordHash = PasswordHasher.hashPassword("Siswa123"),
            statusAktif = true,
            emailTerverifikasi = true
        )

        dao.insertUsers(listOf(adminUser, guruUser, guruUser2, waliUser, siswaUser, siswaUser2))

        val jurusanList = listOf(
            JurusanEntity("jur_rpl", "RPL", "Rekayasa Perangkat Lunak"),
            JurusanEntity("jur_tkj", "TKJ", "Teknik Komputer dan Jaringan"),
            JurusanEntity("jur_mm", "DKV", "Desain Komunikasi Visual")
        )
        dao.insertJurusanList(jurusanList)

        val tahunList = listOf(
            TahunAjaranEntity("ta_2025", "2025/2026", aktif = true),
            TahunAjaranEntity("ta_2024", "2024/2025", aktif = false)
        )
        dao.insertTahunAjaranList(tahunList)

        val semesterList = listOf(
            SemesterEntity("sem_ganjil", "Ganjil", aktif = true),
            SemesterEntity("sem_genap", "Genap", aktif = false)
        )
        dao.insertSemesterList(semesterList)

        val kelasList = listOf(
            KelasEntity("kls_xi_rpl1", "XI RPL 1", "Rekayasa Perangkat Lunak", "XI", "usr_wali_01"),
            KelasEntity("kls_x_rpl1", "X RPL 1", "Rekayasa Perangkat Lunak", "X", ""),
            KelasEntity("kls_xi_tkj1", "XI TKJ 1", "Teknik Komputer dan Jaringan", "XI", "")
        )
        dao.insertKelasList(kelasList)

        val mapelList = listOf(
            MataPelajaranEntity("mpl_mtk", "Matematika", KelompokMapel.UMUM.dbValue),
            MataPelajaranEntity("mpl_bind", "Bahasa Indonesia", KelompokMapel.UMUM.dbValue),
            MataPelajaranEntity("mpl_bing", "Bahasa Inggris", KelompokMapel.UMUM.dbValue),
            MataPelajaranEntity("mpl_pbo", "Pemrograman Berorientasi Objek", KelompokMapel.KEJURUAN.dbValue),
            MataPelajaranEntity("mpl_bd", "Basis Data", KelompokMapel.KEJURUAN.dbValue),
            MataPelajaranEntity("mpl_web", "Pemrograman Web & Mobile", KelompokMapel.KEJURUAN.dbValue)
        )
        dao.insertMataPelajaranList(mapelList)

        val pengampuList = listOf(
            GuruPengampuEntity("gp_1", "usr_guru_01", "mpl_pbo", "kls_xi_rpl1"),
            GuruPengampuEntity("gp_2", "usr_guru_01", "mpl_bd", "kls_xi_rpl1"),
            GuruPengampuEntity("gp_3", "usr_guru_01", "mpl_web", "kls_xi_rpl1"),
            GuruPengampuEntity("gp_4", "usr_guru_01", "mpl_pbo", "kls_x_rpl1"),
            GuruPengampuEntity("gp_5", "usr_guru_02", "mpl_mtk", "kls_xi_rpl1"),
            GuruPengampuEntity("gp_6", "usr_guru_02", "mpl_bind", "kls_xi_rpl1"),
            GuruPengampuEntity("gp_7", "usr_guru_02", "mpl_bing", "kls_xi_rpl1")
        )
        dao.insertGuruPengampuList(pengampuList)

        val siswaList = listOf(
            SiswaEntity("sis_01", "240101", "Andi Pratama", "Laki-laki", "kls_xi_rpl1", "Rekayasa Perangkat Lunak", "2025/2026", "usr_siswa_01"),
            SiswaEntity("sis_02", "240102", "Citra Lestari", "Perempuan", "kls_xi_rpl1", "Rekayasa Perangkat Lunak", "2025/2026", "usr_siswa_02"),
            SiswaEntity("sis_03", "240103", "Bagus Saputra", "Laki-laki", "kls_xi_rpl1", "Rekayasa Perangkat Lunak", "2025/2026", ""),
            SiswaEntity("sis_04", "240104", "Dewi Anggraini", "Perempuan", "kls_xi_rpl1", "Rekayasa Perangkat Lunak", "2025/2026", ""),
            SiswaEntity("sis_05", "240105", "Eko Prasetyo", "Laki-laki", "kls_xi_rpl1", "Rekayasa Perangkat Lunak", "2025/2026", ""),
            SiswaEntity("sis_06", "240106", "Fitri Handayani", "Perempuan", "kls_xi_rpl1", "Rekayasa Perangkat Lunak", "2025/2026", ""),
            SiswaEntity("sis_07", "240107", "Gilang Ramadhan", "Laki-laki", "kls_xi_rpl1", "Rekayasa Perangkat Lunak", "2025/2026", ""),
            SiswaEntity("sis_08", "240108", "Hana Permata", "Perempuan", "kls_xi_rpl1", "Rekayasa Perangkat Lunak", "2025/2026", ""),
            SiswaEntity("sis_09", "240109", "Ilham Akbar", "Laki-laki", "kls_xi_rpl1", "Rekayasa Perangkat Lunak", "2025/2026", ""),
            SiswaEntity("sis_10", "240110", "Jihan Azzahra", "Perempuan", "kls_x_rpl1", "Rekayasa Perangkat Lunak", "2025/2026", ""),
            SiswaEntity("sis_11", "240111", "Kevin Mahendra", "Laki-laki", "kls_xi_tkj1", "Teknik Komputer dan Jaringan", "2025/2026", ""),
            SiswaEntity("sis_12", "240112", "Larasati Putri", "Perempuan", "kls_xi_tkj1", "Teknik Komputer dan Jaringan", "2025/2026", "")
        )
        dao.insertSiswaList(siswaList)

        // Skor realistis terdistribusi Tinggi, Sedang, dan Rendah pada semester Ganjil 2025/2026
        data class GradeProfile(
            val siswaId: String,
            val umum: List<Double>,
            val kejuruan: List<Double>,
            val aasOffset: Double
        )

        val profiles = listOf(
            // Kelompok Tinggi
            GradeProfile("sis_01", listOf(88.0, 90.0, 89.0), listOf(93.0, 91.0, 94.0), 1.0),
            GradeProfile("sis_02", listOf(91.0, 92.0, 90.0), listOf(94.0, 92.0, 95.0), 0.5),
            GradeProfile("sis_04", listOf(87.0, 88.0, 86.0), listOf(90.0, 92.0, 91.0), 1.5),
            GradeProfile("sis_08", listOf(90.0, 89.0, 92.0), listOf(91.0, 93.0, 92.0), 0.0),
            // Kelompok Sedang
            GradeProfile("sis_03", listOf(77.0, 78.0, 76.0), listOf(79.0, 80.0, 78.0), -1.0),
            GradeProfile("sis_06", listOf(78.0, 80.0, 77.0), listOf(81.0, 79.0, 82.0), 0.0),
            GradeProfile("sis_09", listOf(75.0, 76.0, 78.0), listOf(78.0, 77.0, 80.0), -1.5),
            GradeProfile("sis_10", listOf(79.0, 81.0, 78.0), listOf(80.0, 82.0, 81.0), 0.5),
            // Kelompok Rendah
            GradeProfile("sis_05", listOf(64.0, 66.0, 63.0), listOf(65.0, 67.0, 62.0), -2.0),
            GradeProfile("sis_07", listOf(62.0, 65.0, 64.0), listOf(61.0, 64.0, 63.0), -1.5),
            GradeProfile("sis_11", listOf(66.0, 67.0, 65.0), listOf(68.0, 66.0, 67.0), -1.0),
            GradeProfile("sis_12", listOf(61.0, 63.0, 62.0), listOf(64.0, 60.0, 63.0), -2.0)
        )

        val umumIds = listOf("mpl_mtk", "mpl_bind", "mpl_bing")
        val kejuruanIds = listOf("mpl_pbo", "mpl_bd", "mpl_web")
        val nilaiEntities = mutableListOf<NilaiEntity>()
        var idx = 1

        for (p in profiles) {
            umumIds.forEachIndexed { i, mapelId ->
                val skor = p.umum[i]
                nilaiEntities += NilaiEntity(
                    nilaiId = "nil_${idx++}",
                    siswaId = p.siswaId,
                    mapelId = mapelId,
                    semester = "Ganjil",
                    tahunAjaran = "2025/2026",
                    skor = skor,
                    nilaiAsesmen = (skor + p.aasOffset).coerceIn(0.0, 100.0),
                    diinputOleh = "usr_guru_02"
                )
            }
            kejuruanIds.forEachIndexed { i, mapelId ->
                val skor = p.kejuruan[i]
                nilaiEntities += NilaiEntity(
                    nilaiId = "nil_${idx++}",
                    siswaId = p.siswaId,
                    mapelId = mapelId,
                    semester = "Ganjil",
                    tahunAjaran = "2025/2026",
                    skor = skor,
                    nilaiAsesmen = (skor + p.aasOffset).coerceIn(0.0, 100.0),
                    diinputOleh = "usr_guru_01"
                )
            }
        }
        // Tambahkan juga riwayat nilai semester Genap 2024/2025 untuk Andi Pratama
        umumIds.forEachIndexed { i, mapelId ->
            nilaiEntities += NilaiEntity(
                nilaiId = "nil_hist_${i + 1}",
                siswaId = "sis_01",
                mapelId = mapelId,
                semester = "Genap",
                tahunAjaran = "2024/2025",
                skor = 85.0 + i,
                nilaiAsesmen = 86.0 + i,
                diinputOleh = "usr_guru_02"
            )
        }
        kejuruanIds.forEachIndexed { i, mapelId ->
            nilaiEntities += NilaiEntity(
                nilaiId = "nil_hist_${i + 4}",
                siswaId = "sis_01",
                mapelId = mapelId,
                semester = "Genap",
                tahunAjaran = "2024/2025",
                skor = 89.0 + i,
                nilaiAsesmen = 90.0 + i,
                diinputOleh = "usr_guru_01"
            )
        }

        dao.insertNilaiList(nilaiEntities)

        dao.insertAktivitas(
            AktivitasEntity(
                logId = "log_init_1",
                judul = "Inisialisasi Data Akademik",
                deskripsi = "Data awal SMK Media Teknologi (12 siswa, 6 mata pelajaran, nilai Semester Ganjil 2025/2026) siap digunakan.",
                olehNama = "Sistem Akademik",
                olehRole = "ADMIN"
            )
        )
    }
}

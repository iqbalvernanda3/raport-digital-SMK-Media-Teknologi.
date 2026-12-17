package com.example.domain

import com.example.model.*

data class StudentGradeSummary(
    val siswa: SiswaEntity,
    val kelas: KelasEntity?,
    val nilaiList: List<NilaiDetailItem>,
    val rataUmum: Double?,
    val rataKejuruan: Double?,
    val rataAsesmen: Double?,
    val rataKeseluruhan: Double?
)

data class NilaiDetailItem(
    val nilai: NilaiEntity,
    val siswaNama: String,
    val siswaNis: String,
    val namaKelas: String,
    val mapelNama: String,
    val mapelKelompok: KelompokMapel
)

object AcademicDomainHelper {
    fun buildNilaiDetails(
        nilaiList: List<NilaiEntity>,
        siswaList: List<SiswaEntity>,
        kelasList: List<KelasEntity>,
        mapelList: List<MataPelajaranEntity>
    ): List<NilaiDetailItem> {
        val siswaMap = siswaList.associateBy { it.siswaId }
        val kelasMap = kelasList.associateBy { it.kelasId }
        val mapelMap = mapelList.associateBy { it.mapelId }

        return nilaiList.mapNotNull { n ->
            val s = siswaMap[n.siswaId] ?: return@mapNotNull null
            val m = mapelMap[n.mapelId] ?: return@mapNotNull null
            val k = kelasMap[s.kelasId]
            NilaiDetailItem(
                nilai = n,
                siswaNama = s.nama,
                siswaNis = s.nis,
                namaKelas = k?.namaKelas ?: "-",
                mapelNama = m.nama,
                mapelKelompok = KelompokMapel.fromString(m.kelompok)
            )
        }
    }

    fun buildStudentSummary(
        siswa: SiswaEntity,
        kelas: KelasEntity?,
        details: List<NilaiDetailItem>
    ): StudentGradeSummary {
        val myDetails = details.filter { it.nilai.siswaId == siswa.siswaId }
        val umum = myDetails.filter { it.mapelKelompok == KelompokMapel.UMUM }.map { it.nilai.skor }
        val kejuruan = myDetails.filter { it.mapelKelompok == KelompokMapel.KEJURUAN }.map { it.nilai.skor }
        val asesmen = myDetails.map { it.nilai.nilaiAsesmen }
        val allSkor = myDetails.map { it.nilai.skor }

        return StudentGradeSummary(
            siswa = siswa,
            kelas = kelas,
            nilaiList = myDetails,
            rataUmum = if (umum.isNotEmpty()) umum.average() else null,
            rataKejuruan = if (kejuruan.isNotEmpty()) kejuruan.average() else null,
            rataAsesmen = if (asesmen.isNotEmpty()) asesmen.average() else null,
            rataKeseluruhan = if (allSkor.isNotEmpty()) allSkor.average() else null
        )
    }

    fun predikat(skor: Double): String = when {
        skor >= 90.0 -> "A (Sangat Baik)"
        skor >= 80.0 -> "B (Baik)"
        skor >= 70.0 -> "C (Cukup)"
        else -> "D (Perlu Pembinaan)"
    }
}

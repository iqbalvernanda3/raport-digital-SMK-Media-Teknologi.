package com.example.presentation

import com.example.algorithm.KMeansResult
import com.example.model.*

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class Authenticated(val user: UserEntity) : AuthSessionState
}

data class ClusteringRunFeedback(
    val sesi: SesiClusteringEntity,
    val result: KMeansResult,
    val excludedCount: Int
)

data class AppDataSnapshot(
    val users: List<UserEntity> = emptyList(),
    val jurusanList: List<JurusanEntity> = emptyList(),
    val tahunAjaranList: List<TahunAjaranEntity> = emptyList(),
    val semesterList: List<SemesterEntity> = emptyList(),
    val kelasList: List<KelasEntity> = emptyList(),
    val siswaList: List<SiswaEntity> = emptyList(),
    val mapelList: List<MataPelajaranEntity> = emptyList(),
    val guruPengampuList: List<GuruPengampuEntity> = emptyList(),
    val nilaiList: List<NilaiEntity> = emptyList(),
    val sesiClusteringList: List<SesiClusteringEntity> = emptyList(),
    val allHasilClustering: List<HasilClusteringEntity> = emptyList(),
    val allCentroids: List<CentroidClusteringEntity> = emptyList(),
    val aktivitasList: List<AktivitasEntity> = emptyList()
) {
    val activeTahunAjaran: String
        get() = tahunAjaranList.firstOrNull { it.aktif }?.nama
            ?: tahunAjaranList.firstOrNull()?.nama
            ?: "2025/2026"

    val activeSemester: String
        get() = semesterList.firstOrNull { it.aktif }?.nama
            ?: semesterList.firstOrNull()?.nama
            ?: "Ganjil"
}

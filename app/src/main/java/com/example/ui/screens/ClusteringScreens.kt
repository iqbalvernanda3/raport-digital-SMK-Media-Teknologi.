package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.algorithm.KMeansClusteringEngine
import com.example.model.*
import com.example.presentation.AppDataSnapshot
import com.example.presentation.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClusteringProcessScreen(
    currentUser: UserEntity,
    data: AppDataSnapshot,
    isBusy: Boolean,
    viewModel: MainViewModel,
    onCompletedNavigateToResult: () -> Unit,
    modifier: Modifier = Modifier
) {
    val role = UserRole.fromString(currentUser.role)
    if (role != UserRole.ADMIN && role != UserRole.WALI_KELAS) {
        Box(modifier = modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(Icons.Default.Lock, "Akses Terbatas", "Proses K-Means Clustering hanya dapat dijalankan oleh Admin atau Wali Kelas.")
        }
        return
    }

    val waliKelasList = remember(data.kelasList, currentUser.uid) {
        data.kelasList.filter { it.waliKelasId == currentUser.uid }
    }

    var tahunAjaran by remember(data.activeTahunAjaran) { mutableStateOf(data.activeTahunAjaran) }
    var semester by remember(data.activeSemester) { mutableStateOf(data.activeSemester) }
    var tingkat by remember { mutableStateOf("Semua") }
    var selectedKelasId by remember(waliKelasList, role) {
        mutableStateOf(if (role == UserRole.WALI_KELAS) waliKelasList.firstOrNull()?.kelasId ?: "" else "")
    }
    var normalizeMinMax by remember { mutableStateOf(false) }

    val targetSiswa = remember(data.siswaList, data.kelasList, tingkat, selectedKelasId, role) {
        data.siswaList.filter { s ->
            val k = data.kelasList.find { it.kelasId == s.kelasId }
            val matchTingkat = tingkat == "Semua" || k?.tingkat == tingkat
            val matchKelas = selectedKelasId.isBlank() || s.kelasId == selectedKelasId
            if (role == UserRole.WALI_KELAS) {
                s.kelasId == selectedKelasId
            } else {
                matchTingkat && matchKelas
            }
        }
    }

    val previewPrep = remember(targetSiswa, data.kelasList, data.mapelList, data.nilaiList, semester, tahunAjaran) {
        val periodNilai = data.nilaiList.filter { it.semester == semester && it.tahunAjaran == tahunAjaran }
        KMeansClusteringEngine.prepareDataset(targetSiswa, data.kelasList, data.mapelList, periodNilai)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Proses K-Means Clustering (K = 3)",
                subtitle = "Variabel: Rata-rata Mapel Umum, Mapel Kejuruan, dan Asesmen Akhir Semester"
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("1. Parameter Seleksi Data", style = MaterialTheme.typography.titleMedium)

                    Text("Tahun Ajaran", style = MaterialTheme.typography.labelMedium)
                    FilterChipRow(data.tahunAjaranList.map { it.nama }, tahunAjaran, { tahunAjaran = it })

                    Text("Semester", style = MaterialTheme.typography.labelMedium)
                    FilterChipRow(data.semesterList.map { it.nama }, semester, { semester = it })

                    if (role == UserRole.ADMIN) {
                        Text("Tingkat Kelas", style = MaterialTheme.typography.labelMedium)
                        FilterChipRow(listOf("Semua", "X", "XI", "XII"), tingkat, { tingkat = it; selectedKelasId = "" })
                    } else {
                        val kelasNames = waliKelasList.map { it.namaKelas }
                        if (kelasNames.isNotEmpty()) {
                            Text("Kelas Binaan", style = MaterialTheme.typography.labelMedium)
                            FilterChipRow(
                                options = kelasNames,
                                selectedOption = waliKelasList.find { it.kelasId == selectedKelasId }?.namaKelas ?: kelasNames.first(),
                                onSelected = { name ->
                                    selectedKelasId = waliKelasList.find { it.namaKelas == name }?.kelasId ?: ""
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Normalisasi Min-Max [0, 1]", style = MaterialTheme.typography.labelLarge)
                            Text(
                                "Nonaktif = hitung langsung pada skala nilai 0-100 agar mudah dicocokkan dengan perhitungan manual.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = normalizeMinMax, onCheckedChange = { normalizeMinMax = it })
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2. Pratinjau Kelengkapan Data", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        StatMetricCard("Siswa Valid", "${previewPrep.validPoints.size}", Icons.Default.CheckCircle, ClusterHighColor, modifier = Modifier.weight(1f))
                        StatMetricCard("Dilewati", "${previewPrep.excludedCount}", Icons.Default.ErrorOutline, ClusterMediumColor, modifier = Modifier.weight(1f))
                    }
                    if (previewPrep.excludedReasons.isNotEmpty()) {
                        InfoBannerCard(
                            title = "Data Tidak Lengkap Dikecualikan",
                            body = previewPrep.excludedReasons.take(4).joinToString("\n"),
                            containerColor = ClusterMediumContainer,
                            contentColor = ClusterMediumOnContainer
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    viewModel.runClustering(
                        tahunAjaran = tahunAjaran,
                        semester = semester,
                        tingkat = tingkat,
                        kelasIdFilter = selectedKelasId.ifBlank { null },
                        normalisasiMinMax = normalizeMinMax
                    ) {
                        onCompletedNavigateToResult()
                    }
                },
                enabled = !isBusy && previewPrep.validPoints.size >= 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("run_kmeans_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Jalankan K-Means Clustering (K = 3)")
                }
            }
        }

        item {
            InfoBannerCard(
                title = "Metode Euclidean Distance & Pelabelan Objektif",
                body = "Rumus: d(x, c) = sqrt(sum((xj - cj)^2)). Centroid awal dipilih secara deterministik (tertinggi, median, terendah). Label Tinggi, Sedang, dan Rendah ditentukan dari peringkat rata-rata centroid akhir aktual."
            )
        }
    }
}

@Composable
fun ClusteringResultScreen(
    currentUser: UserEntity,
    data: AppDataSnapshot,
    selectedSesiId: String?,
    onNavigateToProcess: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sesi = remember(data.sesiClusteringList, selectedSesiId) {
        if (!selectedSesiId.isNullOrBlank()) {
            data.sesiClusteringList.firstOrNull { it.sesiId == selectedSesiId }
        } else {
            data.sesiClusteringList.firstOrNull()
        }
    }

    if (sesi == null) {
        Box(modifier = modifier.fillMaxSize().padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                EmptyStateCard(
                    icon = Icons.Default.Analytics,
                    title = "Belum Ada Hasil Clustering",
                    message = "Jalankan proses K-Means Clustering terlebih dahulu untuk melihat distribusi kelompok pencapaian akademik."
                )
                val role = UserRole.fromString(currentUser.role)
                if (role == UserRole.ADMIN || role == UserRole.WALI_KELAS) {
                    Button(onClick = onNavigateToProcess, modifier = Modifier.fillMaxWidth()) {
                        Text("Mulai Proses K-Means Clustering")
                    }
                }
            }
        }
        return
    }

    val role = UserRole.fromString(currentUser.role)
    val waliKelasIds = remember(data.kelasList, currentUser.uid) {
        data.kelasList.filter { it.waliKelasId == currentUser.uid }.map { it.kelasId }.toSet()
    }
    val waliSiswaIds = remember(data.siswaList, waliKelasIds) {
        data.siswaList.filter { it.kelasId in waliKelasIds }.map { it.siswaId }.toSet()
    }

    val allCentroids = remember(data.allCentroids, sesi.sesiId) {
        data.allCentroids.filter { it.sesiId == sesi.sesiId }
    }
    val allHasil = remember(data.allHasilClustering, sesi.sesiId, role, waliSiswaIds) {
        val raw = data.allHasilClustering.filter { it.sesiId == sesi.sesiId }
        if (role == UserRole.WALI_KELAS && waliSiswaIds.isNotEmpty() && raw.any { it.siswaId in waliSiswaIds }) {
            // Wali kelas melihat ringkasan sesi atau bisa memfilter kelasnya
            raw
        } else raw
    }

    var search by remember { mutableStateOf("") }
    var clusterFilter by remember { mutableStateOf("Semua") }
    var selectedClusterDetail by remember { mutableStateOf<CentroidClusteringEntity?>(null) }

    val filteredHasil = remember(allHasil, search, clusterFilter) {
        allHasil.filter { h ->
            val matchLabel = clusterFilter == "Semua" || h.label == clusterFilter
            val matchQ = search.isBlank() ||
                h.namaSiswa.contains(search, true) ||
                h.nis.contains(search, true) ||
                h.namaKelas.contains(search, true)
            matchLabel && matchQ
        }
    }

    selectedClusterDetail?.let { centroid ->
        val members = allHasil.filter { it.clusterId == centroid.clusterId }
        AlertDialog(
            onDismissRequest = { selectedClusterDetail = null },
            title = { Text("Detail Cluster ${centroid.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ClusterBadge(label = centroid.label)
                    Text(ClusterLabel.fromString(centroid.label).description, style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Text(
                        "Centroid Akhir:\n• Mapel Umum: ${FormatUtils.formatScore(centroid.centroidUmum)}\n• Mapel Kejuruan: ${FormatUtils.formatScore(centroid.centroidKejuruan)}\n• Asesmen Akhir: ${FormatUtils.formatScore(centroid.centroidAsesmen)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono
                    )
                    HorizontalDivider()
                    Text("Anggota (${members.size} siswa):", style = MaterialTheme.typography.labelLarge)
                    members.take(8).forEach { m ->
                        Text("• ${m.namaSiswa} (${m.namaKelas}) — Jarak: ${FormatUtils.formatScore(m.jarakCentroid)}", style = MaterialTheme.typography.bodySmall)
                    }
                    if (members.size > 8) {
                        Text("...dan ${members.size - 8} siswa lainnya", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedClusterDetail = null }) { Text("Tutup") } }
        )
    }

    val highCount = allHasil.count { it.label == ClusterLabel.TINGGI.label }
    val medCount = allHasil.count { it.label == ClusterLabel.SEDANG.label }
    val lowCount = allHasil.count { it.label == ClusterLabel.RENDAH.label }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    title = "Hasil K-Means Clustering",
                    subtitle = "${sesi.semester} ${sesi.tahunAjaran} • Tingkat ${sesi.tingkat} • ${FormatUtils.formatDateTime(sesi.tanggal)}"
                )
                IconButton(onClick = onNavigateToHistory) {
                    Icon(Icons.Default.History, contentDescription = "Riwayat Clustering")
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatMetricCard("Total Siswa", "${sesi.jumlahSiswa}", Icons.Default.Groups, PrimaryBlue600, modifier = Modifier.weight(1f))
                StatMetricCard("Iterasi", "${sesi.jumlahIterasi}", Icons.Default.Loop, DarkBlue800, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatMetricCard("Nilai SSE", FormatUtils.formatScore(sesi.sse), Icons.Default.Functions, ClusterMediumColor, modifier = Modifier.weight(1f))
                StatMetricCard("Silhouette", FormatUtils.formatScore(sesi.silhouette), Icons.Default.Insights, ClusterHighColor, modifier = Modifier.weight(1f))
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Distribusi Anggota Cluster", style = MaterialTheme.typography.titleMedium)
                    ClusterDistributionDonut(highCount, medCount, lowCount)
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Centroid Akhir & Perbandingan Fitur", style = MaterialTheme.typography.titleMedium)
                    CentroidComparisonChart(allCentroids)
                    HorizontalDivider()
                    Text("Tap kartu cluster untuk membuka detail anggota:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    allCentroids.forEach { c ->
                        Surface(
                            onClick = { selectedClusterDetail = c },
                            shape = RoundedCornerShape(12.dp),
                            color = clusterContainerColor(c.label).copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Cluster ${c.label} (${c.jumlahAnggota} siswa)", style = MaterialTheme.typography.labelLarge, color = clusterOnContainerColor(c.label))
                                    Text(
                                        "Umum: ${FormatUtils.formatScore(c.centroidUmum)} | Kejuruan: ${FormatUtils.formatScore(c.centroidKejuruan)} | AAS: ${FormatUtils.formatScore(c.centroidAsesmen)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMono
                                    )
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = "Detail Cluster")
                            }
                        }
                    }
                }
            }
        }

        item { SearchBarField(search, { search = it }, "Cari siswa, NIS, atau kelas...") }
        item { FilterChipRow(listOf("Semua", "Tinggi", "Sedang", "Rendah"), clusterFilter, { clusterFilter = it }) }

        items(filteredHasil, key = { it.hasilId }) { h ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(h.namaSiswa, style = MaterialTheme.typography.titleMedium)
                            Text("NIS ${h.nis} • ${h.namaKelas}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ClusterBadge(h.label)
                    }
                    Text(
                        "Umum: ${FormatUtils.formatScore(h.rataUmum)}  •  Kejuruan: ${FormatUtils.formatScore(h.rataKejuruan)}  •  AAS: ${FormatUtils.formatScore(h.rataAsesmen)}  •  Jarak: ${FormatUtils.formatScore(h.jarakCentroid)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono
                    )
                }
            }
        }

        item {
            InfoBannerCard(
                title = "Catatan Penelitian",
                body = "Hasil clustering hanya menjadi informasi pendukung evaluasi dan pembinaan akademik, bukan penentu kelulusan siswa."
            )
        }
    }
}

@Composable
fun ClusteringHistoryScreen(
    data: AppDataSnapshot,
    onSelectSession: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var semFilter by remember { mutableStateOf("Semua") }

    val filtered = remember(data.sesiClusteringList, search, semFilter) {
        data.sesiClusteringList.filter { s ->
            val matchSem = semFilter == "Semua" || s.semester == semFilter
            val matchQ = search.isBlank() ||
                s.tahunAjaran.contains(search, true) ||
                s.tingkat.contains(search, true) ||
                s.dibuatOlehNama.contains(search, true)
            matchSem && matchQ
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            SectionHeader(
                title = "Riwayat Proses Clustering",
                subtitle = "${filtered.size} sesi tersimpan permanen tanpa menimpa riwayat lama"
            )
        }
        item { SearchBarField(search, { search = it }, "Cari tahun ajaran, tingkat, atau pelaksana...") }
        item { FilterChipRow(listOf("Semua", "Ganjil", "Genap"), semFilter, { semFilter = it }) }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.History,
                    title = "Belum Ada Riwayat",
                    message = "Setiap proses K-Means Clustering yang dijalankan akan tercatat rapi di halaman ini."
                )
            }
        }

        items(filtered, key = { it.sesiId }) { sesi ->
            Card(
                onClick = { onSelectSession(sesi.sesiId) },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${sesi.semester} ${sesi.tahunAjaran} • Tingkat ${sesi.tingkat}", style = MaterialTheme.typography.titleMedium)
                        Text("K=${sesi.jumlahK}", style = MaterialTheme.typography.labelLarge, color = PrimaryBlue600, fontFamily = JetBrainsMono)
                    }
                    Text(
                        "Tanggal: ${FormatUtils.formatDateTime(sesi.tanggal)} • Pelaksana: ${sesi.dibuatOlehNama}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Siswa: ${sesi.jumlahSiswa}  |  Iterasi: ${sesi.jumlahIterasi}  |  SSE: ${FormatUtils.formatScore(sesi.sse)}  |  Silhouette: ${FormatUtils.formatScore(sesi.silhouette)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono
                    )
                }
            }
        }
    }
}

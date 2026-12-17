package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AcademicDomainHelper
import com.example.model.*
import com.example.presentation.AppDataSnapshot
import com.example.presentation.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PrimaryBlue600
import com.example.utils.FormatUtils
import com.example.utils.PdfReportGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicAchievementScreen(
    currentUser: UserEntity,
    data: AppDataSnapshot,
    modifier: Modifier = Modifier
) {
    val role = UserRole.fromString(currentUser.role)
    val allowedSiswa = remember(data.siswaList, data.kelasList, data.guruPengampuList, currentUser, role) {
        when (role) {
            UserRole.SISWA -> data.siswaList.filter { it.uidAkun == currentUser.uid }
            UserRole.WALI_KELAS -> {
                val waliIds = data.kelasList.filter { it.waliKelasId == currentUser.uid }.map { it.kelasId }.toSet()
                data.siswaList.filter { it.kelasId in waliIds }
            }
            UserRole.GURU -> {
                val guruKelasIds = data.guruPengampuList.filter { it.guruUid == currentUser.uid }.map { it.kelasId }.toSet()
                data.siswaList.filter { it.kelasId in guruKelasIds }
            }
            UserRole.ADMIN -> data.siswaList
        }
    }

    var selectedSiswaId by remember(allowedSiswa) { mutableStateOf(allowedSiswa.firstOrNull()?.siswaId ?: "") }
    var expSiswa by remember { mutableStateOf(false) }

    val selectedSiswa = allowedSiswa.find { it.siswaId == selectedSiswaId }
    val selectedKelas = data.kelasList.find { it.kelasId == selectedSiswa?.kelasId }

    val periodNilai = remember(data.nilaiList, selectedSiswa, data.activeSemester, data.activeTahunAjaran) {
        if (selectedSiswa == null) emptyList()
        else data.nilaiList.filter {
            it.siswaId == selectedSiswa.siswaId &&
                it.semester == data.activeSemester &&
                it.tahunAjaran == data.activeTahunAjaran
        }
    }
    val details = remember(periodNilai, selectedSiswa, data.kelasList, data.mapelList) {
        if (selectedSiswa == null) emptyList()
        else AcademicDomainHelper.buildNilaiDetails(periodNilai, listOf(selectedSiswa), data.kelasList, data.mapelList)
    }
    val summary = selectedSiswa?.let { AcademicDomainHelper.buildStudentSummary(it, selectedKelas, details) }

    val latestCluster = remember(data.sesiClusteringList, data.allHasilClustering, selectedSiswa) {
        val latest = data.sesiClusteringList.firstOrNull() ?: return@remember null
        if (selectedSiswa == null) null
        else data.allHasilClustering.firstOrNull { it.sesiId == latest.sesiId && it.siswaId == selectedSiswa.siswaId }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Informasi Pencapaian Akademik",
                subtitle = "Periode ${data.activeSemester} ${data.activeTahunAjaran}"
            )
        }

        if (role != UserRole.SISWA && allowedSiswa.isNotEmpty()) {
            item {
                ExposedDropdownMenuBox(expanded = expSiswa, onExpandedChange = { expSiswa = !expSiswa }) {
                    OutlinedTextField(
                        value = selectedSiswa?.let { "${it.nama} (${it.nis})" } ?: "Pilih Siswa",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pilih Siswa") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expSiswa) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expSiswa, onDismissRequest = { expSiswa = false }) {
                        allowedSiswa.forEach { s ->
                            DropdownMenuItem(text = { Text("${s.nama} (${s.nis})") }, onClick = { selectedSiswaId = s.siswaId; expSiswa = false })
                        }
                    }
                }
            }
        }

        if (summary == null) {
            item {
                EmptyStateCard(Icons.Default.PersonOff, "Data Siswa Tidak Tersedia", "Belum ada profil siswa yang terhubung untuk ditampilkan.")
            }
            return@LazyColumn
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(summary.siswa.nama, style = MaterialTheme.typography.headlineSmall)
                    Text("NIS: ${summary.siswa.nis} • ${summary.kelas?.namaKelas ?: "-"} • ${summary.siswa.jurusan}", style = MaterialTheme.typography.bodyMedium, color = PrimaryBlue600)
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Rata-Rata Umum", style = MaterialTheme.typography.bodySmall)
                            Text(FormatUtils.formatScore(summary.rataUmum), style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMono)
                        }
                        Column {
                            Text("Rata-Rata Kejuruan", style = MaterialTheme.typography.bodySmall)
                            Text(FormatUtils.formatScore(summary.rataKejuruan), style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMono)
                        }
                        Column {
                            Text("Rata-Rata AAS", style = MaterialTheme.typography.bodySmall)
                            Text(FormatUtils.formatScore(summary.rataAsesmen), style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMono)
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kategori Hasil K-Means Clustering", style = MaterialTheme.typography.titleMedium)
                    if (latestCluster != null) {
                        ClusterBadge(latestCluster.label)
                        Text(ClusterLabel.fromString(latestCluster.label).description, style = MaterialTheme.typography.bodyMedium)
                        Text("Jarak ke centroid kelompok: ${FormatUtils.formatScore(latestCluster.jarakCentroid)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono)
                    } else {
                        Text("Hasil pengelompokan belum tersedia untuk siswa ini pada sesi clustering terakhir.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            InfoBannerCard(
                title = "Informasi Akademik Penting",
                body = "Hasil clustering hanya menjadi informasi pendukung evaluasi dan pembinaan akademik, bukan penentu kelulusan siswa."
            )
        }

        item { SectionHeader("Rincian Nilai Mata Pelajaran") }
        items(summary.nilaiList, key = { it.nilai.nilaiId }) { item ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.mapelNama, style = MaterialTheme.typography.titleSmall)
                        Text(item.mapelKelompok.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(FormatUtils.formatScore(item.nilai.skor), style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold)
                        Text("AAS: ${FormatUtils.formatScore(item.nilai.nilaiAsesmen)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicReportScreen(
    currentUser: UserEntity,
    data: AppDataSnapshot,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val role = UserRole.fromString(currentUser.role)
    var tabIndex by remember { mutableIntStateOf(0) }
    var selectedSemester by remember(data.activeSemester) { mutableStateOf(data.activeSemester) }
    var selectedTahun by remember(data.activeTahunAjaran) { mutableStateOf(data.activeTahunAjaran) }

    val allowedSiswa = remember(data.siswaList, data.kelasList, data.guruPengampuList, currentUser, role) {
        when (role) {
            UserRole.SISWA -> data.siswaList.filter { it.uidAkun == currentUser.uid }
            UserRole.WALI_KELAS -> {
                val waliIds = data.kelasList.filter { it.waliKelasId == currentUser.uid }.map { it.kelasId }.toSet()
                data.siswaList.filter { it.kelasId in waliIds }
            }
            UserRole.GURU -> {
                val guruKelasIds = data.guruPengampuList.filter { it.guruUid == currentUser.uid }.map { it.kelasId }.toSet()
                data.siswaList.filter { it.kelasId in guruKelasIds }
            }
            UserRole.ADMIN -> data.siswaList
        }
    }

    var selectedSiswaId by remember(allowedSiswa) { mutableStateOf(allowedSiswa.firstOrNull()?.siswaId ?: "") }
    var expSiswa by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Raport Individu") })
            if (role != UserRole.SISWA) {
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Laporan Kelas") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Clustering") })
            }
        }

        when (tabIndex) {
            0 -> {
                val siswa = allowedSiswa.find { it.siswaId == selectedSiswaId }
                val kelas = data.kelasList.find { it.kelasId == siswa?.kelasId }
                val nilaiFiltered = if (siswa == null) emptyList() else {
                    data.nilaiList.filter { it.siswaId == siswa.siswaId && it.semester == selectedSemester && it.tahunAjaran == selectedTahun }
                }
                val details = if (siswa == null) emptyList() else {
                    AcademicDomainHelper.buildNilaiDetails(nilaiFiltered, listOf(siswa), data.kelasList, data.mapelList)
                }
                val summary = siswa?.let { AcademicDomainHelper.buildStudentSummary(it, kelas, details) }
                val clusterRes = siswa?.let { s ->
                    val sesi = data.sesiClusteringList.firstOrNull { it.semester == selectedSemester && it.tahunAjaran == selectedTahun }
                    sesi?.let { se -> data.allHasilClustering.firstOrNull { it.sesiId == se.sesiId && it.siswaId == s.siswaId } }
                }

                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        SectionHeader("Raport Digital Individu", "Cetak atau bagikan laporan hasil belajar dalam format PDF")
                    }
                    item { FilterChipRow(data.tahunAjaranList.map { it.nama }, selectedTahun, { selectedTahun = it }) }
                    item { FilterChipRow(data.semesterList.map { it.nama }, selectedSemester, { selectedSemester = it }) }

                    if (role != UserRole.SISWA && allowedSiswa.isNotEmpty()) {
                        item {
                            ExposedDropdownMenuBox(expanded = expSiswa, onExpandedChange = { expSiswa = !expSiswa }) {
                                OutlinedTextField(
                                    value = siswa?.let { "${it.nama} (${it.nis})" } ?: "Pilih Siswa",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Pilih Siswa") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expSiswa) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = expSiswa, onDismissRequest = { expSiswa = false }) {
                                    allowedSiswa.forEach { s ->
                                        DropdownMenuItem(text = { Text("${s.nama} (${s.nis})") }, onClick = { selectedSiswaId = s.siswaId; expSiswa = false })
                                    }
                                }
                            }
                        }
                    }

                    if (summary != null) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${summary.siswa.nama} • NIS ${summary.siswa.nis}", style = MaterialTheme.typography.titleMedium)
                                    Text("${summary.kelas?.namaKelas ?: "-"} • ${summary.siswa.jurusan}", style = MaterialTheme.typography.bodySmall)
                                    Text("Rata-Rata Nilai: ${FormatUtils.formatScore(summary.rataKeseluruhan)}", style = MaterialTheme.typography.labelLarge, color = PrimaryBlue600, fontFamily = JetBrainsMono)
                                    if (clusterRes != null) {
                                        ClusterBadge(clusterRes.label)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = {
                                            val pdf = PdfReportGenerator.generateIndividualRaportPdf(
                                                context = context,
                                                summary = summary,
                                                semester = selectedSemester,
                                                tahunAjaran = selectedTahun,
                                                clusteringResult = clusterRes
                                            )
                                            viewModel.notifyMessage(true, "PDF Raport dibuat: ${pdf.name}")
                                            PdfReportGenerator.sharePdf(context, pdf, "Raport ${summary.siswa.nama}")
                                        },
                                        modifier = Modifier.fillMaxWidth().testTag("export_individual_pdf_button")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Ekspor & Bagikan Raport PDF")
                                    }
                                }
                            }
                        }
                        items(summary.nilaiList, key = { it.nilai.nilaiId }) { d ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(d.mapelNama, style = MaterialTheme.typography.titleSmall)
                                        Text(AcademicDomainHelper.predikat(d.nilai.skor), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(FormatUtils.formatScore(d.nilai.skor), style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMono)
                                }
                            }
                        }
                    } else {
                        item { EmptyStateCard(Icons.Default.PictureAsPdf, "Data Raport Kosong", "Pilih siswa dan periode yang memiliki data nilai.") }
                    }
                }
            }
            1 -> {
                val allowedKelas = when (role) {
                    UserRole.WALI_KELAS -> data.kelasList.filter { it.waliKelasId == currentUser.uid }
                    UserRole.GURU -> {
                        val kIds = data.guruPengampuList.filter { it.guruUid == currentUser.uid }.map { it.kelasId }.toSet()
                        data.kelasList.filter { it.kelasId in kIds }
                    }
                    else -> data.kelasList
                }
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { SectionHeader("Laporan Nilai Kelas", "Rekapitulasi nilai per kelas sesuai kewenangan") }
                    item { FilterChipRow(data.tahunAjaranList.map { it.nama }, selectedTahun, { selectedTahun = it }) }
                    item { FilterChipRow(data.semesterList.map { it.nama }, selectedSemester, { selectedSemester = it }) }
                    items(allowedKelas, key = { it.kelasId }) { kelas ->
                        val siswaKelas = data.siswaList.filter { it.kelasId == kelas.kelasId }
                        val sIds = siswaKelas.map { it.siswaId }.toSet()
                        val nilaiKelas = data.nilaiList.filter {
                            it.siswaId in sIds && it.semester == selectedSemester && it.tahunAjaran == selectedTahun
                        }
                        val avg = if (nilaiKelas.isNotEmpty()) nilaiKelas.map { it.skor }.average() else null
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(kelas.namaKelas, style = MaterialTheme.typography.titleMedium)
                                    Text("${siswaKelas.size} siswa • ${kelas.jurusan}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(FormatUtils.formatScore(avg), style = MaterialTheme.typography.headlineSmall, fontFamily = JetBrainsMono, color = PrimaryBlue600)
                            }
                        }
                    }
                }
            }
            else -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { SectionHeader("Laporan Hasil Clustering PDF", "Ekspor laporan lengkap sesi K-Means Clustering") }
                    if (data.sesiClusteringList.isEmpty()) {
                        item { EmptyStateCard(Icons.Default.Analytics, "Belum Ada Laporan", "Jalankan K-Means Clustering terlebih dahulu.") }
                    }
                    items(data.sesiClusteringList, key = { it.sesiId }) { sesi ->
                        val centroids = data.allCentroids.filter { it.sesiId == sesi.sesiId }
                        val hasil = data.allHasilClustering.filter { it.sesiId == sesi.sesiId }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${sesi.semester} ${sesi.tahunAjaran} • Tingkat ${sesi.tingkat}", style = MaterialTheme.typography.titleMedium)
                                Text("${sesi.jumlahSiswa} siswa • SSE: ${FormatUtils.formatScore(sesi.sse)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono)
                                Button(
                                    onClick = {
                                        val pdf = PdfReportGenerator.generateClusteringSessionPdf(context, sesi, centroids, hasil)
                                        viewModel.notifyMessage(true, "Laporan PDF dibuat: ${pdf.name}")
                                        PdfReportGenerator.sharePdf(context, pdf, "Laporan Clustering ${sesi.semester} ${sesi.tahunAjaran}")
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Ekspor & Bagikan Laporan PDF")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

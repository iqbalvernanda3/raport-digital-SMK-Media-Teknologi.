package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.AcademicDomainHelper
import com.example.model.*
import com.example.presentation.AppDataSnapshot
import com.example.presentation.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.FormatUtils

@Composable
fun KelasJurusanScreen(
    data: AppDataSnapshot,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }

    var editingKelas by remember { mutableStateOf<KelasEntity?>(null) }
    var showKelasDialog by remember { mutableStateOf(false) }
    var deletingKelas by remember { mutableStateOf<KelasEntity?>(null) }

    var showJurusanDialog by remember { mutableStateOf(false) }
    var editingJurusan by remember { mutableStateOf<JurusanEntity?>(null) }
    var showTaDialog by remember { mutableStateOf(false) }
    var showSemDialog by remember { mutableStateOf(false) }

    if (showKelasDialog) {
        KelasFormDialog(
            initial = editingKelas,
            jurusanList = data.jurusanList,
            waliList = data.users.filter { UserRole.fromString(it.role) == UserRole.WALI_KELAS },
            onDismiss = { showKelasDialog = false; editingKelas = null },
            onSave = { nama, jur, tingkat, waliId ->
                viewModel.saveKelas(editingKelas?.kelasId, nama, jur, tingkat, waliId) {
                    showKelasDialog = false
                    editingKelas = null
                }
            }
        )
    }

    deletingKelas?.let { k ->
        ConfirmDeleteDialog(
            title = "Hapus Kelas",
            message = "Yakin menghapus kelas ${k.namaKelas}?",
            onConfirm = { viewModel.deleteKelas(k.kelasId); deletingKelas = null },
            onDismiss = { deletingKelas = null }
        )
    }

    if (showJurusanDialog) {
        var kode by remember { mutableStateOf(editingJurusan?.kode ?: "") }
        var nama by remember { mutableStateOf(editingJurusan?.nama ?: "") }
        AlertDialog(
            onDismissRequest = { showJurusanDialog = false; editingJurusan = null },
            title = { Text(if (editingJurusan == null) "Tambah Jurusan" else "Ubah Jurusan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = kode, onValueChange = { kode = it }, label = { Text("Kode (mis. RPL)") }, singleLine = true)
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Jurusan") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveJurusan(editingJurusan?.jurusanId, kode, nama) {
                        showJurusanDialog = false; editingJurusan = null
                    }
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showJurusanDialog = false; editingJurusan = null }) { Text("Batal") } }
        )
    }

    if (showTaDialog) {
        var taNama by remember { mutableStateOf("") }
        var aktif by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showTaDialog = false },
            title = { Text("Tambah Tahun Ajaran") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = taNama, onValueChange = { taNama = it }, label = { Text("Contoh: 2026/2027") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Jadikan Aktif")
                        Switch(checked = aktif, onCheckedChange = { aktif = it })
                    }
                }
            },
            confirmButton = { Button(onClick = { viewModel.saveTahunAjaran(null, taNama, aktif) { showTaDialog = false } }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { showTaDialog = false }) { Text("Batal") } }
        )
    }

    if (showSemDialog) {
        var semNama by remember { mutableStateOf("") }
        var aktif by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showSemDialog = false },
            title = { Text("Tambah Semester") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = semNama, onValueChange = { semNama = it }, label = { Text("Contoh: Ganjil / Genap") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Jadikan Aktif")
                        Switch(checked = aktif, onCheckedChange = { aktif = it })
                    }
                }
            },
            confirmButton = { Button(onClick = { viewModel.saveSemester(null, semNama, aktif) { showSemDialog = false } }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { showSemDialog = false }) { Text("Batal") } }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Kelas") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Jurusan") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Periode") })
        }

        when (tabIndex) {
            0 -> {
                val filtered = data.kelasList.filter {
                    search.isBlank() || it.namaKelas.contains(search, true) || it.jurusan.contains(search, true)
                }
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader("Data Kelas", "${filtered.size} kelas")
                            Button(onClick = { editingKelas = null; showKelasDialog = true }) {
                                Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("Kelas")
                            }
                        }
                    }
                    item { SearchBarField(search, { search = it }, "Cari nama kelas atau jurusan...") }
                    items(filtered, key = { it.kelasId }) { k ->
                        val waliNama = data.users.find { it.uid == k.waliKelasId }?.nama ?: "Belum ditentukan"
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${k.namaKelas} • Tingkat ${k.tingkat}", style = MaterialTheme.typography.titleMedium)
                                    Text(k.jurusan, style = MaterialTheme.typography.bodySmall, color = PrimaryBlue600)
                                    Text("Wali Kelas: $waliNama", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    IconButton(onClick = { editingKelas = k; showKelasDialog = true }) { Icon(Icons.Default.Edit, "Ubah Kelas", tint = PrimaryBlue600) }
                                    IconButton(onClick = { deletingKelas = k }) { Icon(Icons.Default.Delete, "Hapus Kelas", tint = ClusterLowColor) }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader("Program Keahlian / Jurusan", "${data.jurusanList.size} jurusan")
                            Button(onClick = { editingJurusan = null; showJurusanDialog = true }) {
                                Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("Jurusan")
                            }
                        }
                    }
                    items(data.jurusanList, key = { it.jurusanId }) { j ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(j.kode, style = MaterialTheme.typography.labelLarge, color = PrimaryBlue600)
                                    Text(j.nama, style = MaterialTheme.typography.titleMedium)
                                }
                                Row {
                                    IconButton(onClick = { editingJurusan = j; showJurusanDialog = true }) { Icon(Icons.Default.Edit, "Edit", tint = PrimaryBlue600) }
                                    IconButton(onClick = { viewModel.deleteJurusan(j.jurusanId) }) { Icon(Icons.Default.Delete, "Hapus", tint = ClusterLowColor) }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader("Tahun Ajaran", "Tap untuk mengaktifkan periode")
                            OutlinedButton(onClick = { showTaDialog = true }) { Text("Tambah TA") }
                        }
                    }
                    items(data.tahunAjaranList, key = { it.tahunId }) { ta ->
                        Card(
                            onClick = { viewModel.activateTahunAjaran(ta.tahunId) },
                            colors = CardDefaults.cardColors(containerColor = if (ta.aktif) PrimaryBlue50 else MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (ta.aktif) PrimaryBlue600 else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(ta.nama, style = MaterialTheme.typography.titleMedium)
                                if (ta.aktif) Text("Aktif", color = ClusterHighColor, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SectionHeader("Semester", "Tap untuk mengaktifkan semester")
                            OutlinedButton(onClick = { showSemDialog = true }) { Text("Tambah Sem") }
                        }
                    }
                    items(data.semesterList, key = { it.semesterId }) { s ->
                        Card(
                            onClick = { viewModel.activateSemester(s.semesterId) },
                            colors = CardDefaults.cardColors(containerColor = if (s.aktif) PrimaryBlue50 else MaterialTheme.colorScheme.surface),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (s.aktif) PrimaryBlue600 else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Semester ${s.nama}", style = MaterialTheme.typography.titleMedium)
                                if (s.aktif) Text("Aktif", color = ClusterHighColor, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KelasFormDialog(
    initial: KelasEntity?,
    jurusanList: List<JurusanEntity>,
    waliList: List<UserEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var namaKelas by remember { mutableStateOf(initial?.namaKelas ?: "") }
    var jurusan by remember { mutableStateOf(initial?.jurusan ?: jurusanList.firstOrNull()?.nama ?: "") }
    var tingkat by remember { mutableStateOf(initial?.tingkat ?: "XI") }
    var waliId by remember { mutableStateOf(initial?.waliKelasId ?: "") }
    var expJur by remember { mutableStateOf(false) }
    var expWali by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Kelas" else "Ubah Kelas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = namaKelas, onValueChange = { namaKelas = it }, label = { Text("Nama Kelas (mis. XI RPL 2)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("X", "XI", "XII").forEach { t ->
                        FilterChip(selected = tingkat == t, onClick = { tingkat = t }, label = { Text("Kelas $t") })
                    }
                }
                ExposedDropdownMenuBox(expanded = expJur, onExpandedChange = { expJur = !expJur }) {
                    OutlinedTextField(
                        value = jurusan,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Jurusan") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expJur) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expJur, onDismissRequest = { expJur = false }) {
                        jurusanList.forEach { j ->
                            DropdownMenuItem(text = { Text(j.nama) }, onClick = { jurusan = j.nama; expJur = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = expWali, onExpandedChange = { expWali = !expWali }) {
                    OutlinedTextField(
                        value = waliList.find { it.uid == waliId }?.nama ?: "Belum Ditentukan",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Wali Kelas") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expWali) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expWali, onDismissRequest = { expWali = false }) {
                        DropdownMenuItem(text = { Text("Belum Ditentukan") }, onClick = { waliId = ""; expWali = false })
                        waliList.forEach { w ->
                            DropdownMenuItem(text = { Text(w.nama) }, onClick = { waliId = w.uid; expWali = false })
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(namaKelas, jurusan, tingkat, waliId) }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun MapelManagementScreen(
    data: AppDataSnapshot,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var groupFilter by remember { mutableStateOf("Semua") }
    var editingMapel by remember { mutableStateOf<MataPelajaranEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingMapel by remember { mutableStateOf<MataPelajaranEntity?>(null) }

    val filtered = data.mapelList.filter { m ->
        val matchGroup = when (groupFilter) {
            "Umum" -> m.kelompok == KelompokMapel.UMUM.dbValue
            "Kejuruan" -> m.kelompok == KelompokMapel.KEJURUAN.dbValue
            else -> true
        }
        val matchSearch = search.isBlank() || m.nama.contains(search, true)
        matchGroup && matchSearch
    }

    if (showForm) {
        var nama by remember { mutableStateOf(editingMapel?.nama ?: "") }
        var kelompok by remember {
            mutableStateOf(editingMapel?.let { KelompokMapel.fromString(it.kelompok) } ?: KelompokMapel.UMUM)
        }
        AlertDialog(
            onDismissRequest = { showForm = false; editingMapel = null },
            title = { Text(if (editingMapel == null) "Tambah Mata Pelajaran" else "Edit Mata Pelajaran") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Mata Pelajaran") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KelompokMapel.entries.forEach { k ->
                            FilterChip(
                                selected = kelompok == k,
                                onClick = { kelompok = k },
                                label = { Text(if (k == KelompokMapel.UMUM) "Umum" else "Kejuruan") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveMapel(editingMapel?.mapelId, nama, kelompok) { showForm = false; editingMapel = null }
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showForm = false; editingMapel = null }) { Text("Batal") } }
        )
    }

    deletingMapel?.let { m ->
        ConfirmDeleteDialog(
            title = "Hapus Mata Pelajaran",
            message = "Yakin menghapus mata pelajaran ${m.nama}?",
            onConfirm = { viewModel.deleteMapel(m.mapelId); deletingMapel = null },
            onDismiss = { deletingMapel = null }
        )
    }

    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeader("Mata Pelajaran", "${filtered.size} mapel (Umum & Kejuruan)")
                Button(onClick = { editingMapel = null; showForm = true }) {
                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("Mapel")
                }
            }
        }
        item { SearchBarField(search, { search = it }, "Cari mata pelajaran...") }
        item { FilterChipRow(listOf("Semua", "Umum", "Kejuruan"), groupFilter, { groupFilter = it }) }
        items(filtered, key = { it.mapelId }) { m ->
            val isUmum = m.kelompok == KelompokMapel.UMUM.dbValue
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(m.nama, style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (isUmum) "Kelompok Umum" else "Kelompok Kejuruan",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isUmum) InfoBlue else PrimaryBlue600
                        )
                    }
                    Row {
                        IconButton(onClick = { editingMapel = m; showForm = true }) { Icon(Icons.Default.Edit, "Ubah", tint = PrimaryBlue600) }
                        IconButton(onClick = { deletingMapel = m }) { Icon(Icons.Default.Delete, "Hapus", tint = ClusterLowColor) }
                    }
                }
            }
        }
    }
}

@Composable
fun NilaiManagementScreen(
    currentUser: UserEntity,
    data: AppDataSnapshot,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val role = UserRole.fromString(currentUser.role)
    val canMutate = role == UserRole.ADMIN || role == UserRole.GURU

    val guruAssignments = remember(data.guruPengampuList, currentUser.uid) {
        data.guruPengampuList.filter { it.guruUid == currentUser.uid }
    }
    val waliKelasIds = remember(data.kelasList, currentUser.uid) {
        data.kelasList.filter { it.waliKelasId == currentUser.uid }.map { it.kelasId }.toSet()
    }
    val ownSiswa = remember(data.siswaList, currentUser.uid) {
        data.siswaList.firstOrNull { it.uidAkun == currentUser.uid }
    }

    // Scope nilai berdasarkan role secara ketat
    val scopedNilai = remember(data.nilaiList, data.siswaList, guruAssignments, waliKelasIds, ownSiswa, role) {
        when (role) {
            UserRole.ADMIN -> data.nilaiList
            UserRole.WALI_KELAS -> {
                val allowedSiswa = data.siswaList.filter { it.kelasId in waliKelasIds }.map { it.siswaId }.toSet()
                data.nilaiList.filter { it.siswaId in allowedSiswa }
            }
            UserRole.GURU -> {
                val siswaMap = data.siswaList.associateBy { it.siswaId }
                data.nilaiList.filter { n ->
                    val sKelas = siswaMap[n.siswaId]?.kelasId ?: ""
                    guruAssignments.any { it.mapelId == n.mapelId && it.kelasId == sKelas }
                }
            }
            UserRole.SISWA -> {
                if (ownSiswa == null) emptyList()
                else data.nilaiList.filter { it.siswaId == ownSiswa.siswaId }
            }
        }
    }

    var tabIndex by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var selectedSemester by remember { mutableStateOf(data.activeSemester) }
    var selectedTahun by remember { mutableStateOf(data.activeTahunAjaran) }
    var selectedKelas by remember { mutableStateOf("Semua") }
    var selectedMapel by remember { mutableStateOf("Semua") }

    var editingNilai by remember { mutableStateOf<NilaiEntity?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var deletingNilai by remember { mutableStateOf<NilaiEntity?>(null) }

    val details = remember(scopedNilai, data.siswaList, data.kelasList, data.mapelList) {
        AcademicDomainHelper.buildNilaiDetails(scopedNilai, data.siswaList, data.kelasList, data.mapelList)
    }

    val filteredDetails = remember(details, search, selectedSemester, selectedTahun, selectedKelas, selectedMapel) {
        details.filter { d ->
            val matchSem = selectedSemester == "Semua" || d.nilai.semester == selectedSemester
            val matchTa = selectedTahun == "Semua" || d.nilai.tahunAjaran == selectedTahun
            val matchKelas = selectedKelas == "Semua" || d.namaKelas == selectedKelas
            val matchMapel = selectedMapel == "Semua" || d.mapelNama == selectedMapel
            val matchQ = search.isBlank() ||
                d.siswaNama.contains(search, true) ||
                d.siswaNis.contains(search, true) ||
                d.mapelNama.contains(search, true)
            matchSem && matchTa && matchKelas && matchMapel && matchQ
        }
    }

    if (showForm && canMutate) {
        val allowedSiswa = if (role == UserRole.ADMIN) {
            data.siswaList
        } else {
            val allowedK = guruAssignments.map { it.kelasId }.toSet()
            data.siswaList.filter { it.kelasId in allowedK }
        }
        val allowedMapel = if (role == UserRole.ADMIN) {
            data.mapelList
        } else {
            val allowedM = guruAssignments.map { it.mapelId }.toSet()
            data.mapelList.filter { it.mapelId in allowedM }
        }

        NilaiFormDialog(
            initial = editingNilai,
            siswaList = allowedSiswa,
            mapelList = allowedMapel,
            tahunAjaranList = data.tahunAjaranList,
            semesterList = data.semesterList,
            defaultTahun = data.activeTahunAjaran,
            defaultSemester = data.activeSemester,
            onDismiss = { showForm = false; editingNilai = null },
            onSave = { sId, mId, sem, ta, skor, aas ->
                viewModel.saveNilai(editingNilai?.nilaiId, sId, mId, sem, ta, skor, aas) {
                    showForm = false; editingNilai = null
                }
            }
        )
    }

    deletingNilai?.let { n ->
        ConfirmDeleteDialog(
            title = "Hapus Nilai",
            message = "Apakah Anda yakin ingin menghapus nilai ini?",
            onConfirm = { viewModel.deleteNilai(n.nilaiId); deletingNilai = null },
            onDismiss = { deletingNilai = null }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Daftar Nilai") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Rekap Rata-Rata") })
        }

        val taOptions = remember(data.tahunAjaranList) { listOf("Semua") + data.tahunAjaranList.map { it.nama } }
        val semOptions = remember(data.semesterList) { listOf("Semua") + data.semesterList.map { it.nama } }
        val kelasOptions = remember(data.kelasList) { listOf("Semua") + data.kelasList.map { it.namaKelas } }
        val mapelOptions = remember(data.mapelList) { listOf("Semua") + data.mapelList.map { it.nama } }

        if (tabIndex == 0) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        SectionHeader(
                            title = if (role == UserRole.SISWA) "Nilai Akademik Saya" else "Pengelolaan Nilai Akademik",
                            subtitle = "${filteredDetails.size} entri nilai"
                        )
                        if (canMutate) {
                            Button(
                                onClick = { editingNilai = null; showForm = true },
                                modifier = Modifier.testTag("add_nilai_button")
                            ) {
                                Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("Input")
                            }
                        }
                    }
                }
                item { SearchBarField(search, { search = it }, "Cari siswa, NIS, atau mata pelajaran...") }
                item { FilterChipRow(taOptions, selectedTahun, { selectedTahun = it }) }
                item { FilterChipRow(semOptions, selectedSemester, { selectedSemester = it }) }
                if (role != UserRole.SISWA) {
                    item { FilterChipRow(kelasOptions, selectedKelas, { selectedKelas = it }) }
                }
                item { FilterChipRow(mapelOptions, selectedMapel, { selectedMapel = it }) }

                if (filteredDetails.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.Grade, "Belum Ada Nilai", "Tidak ada nilai akademik yang sesuai dengan filter.") }
                }
                items(filteredDetails, key = { it.nilai.nilaiId }) { item ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(item.mapelNama, style = MaterialTheme.typography.titleMedium)
                                Text("${item.siswaNama} (${item.siswaNis}) • ${item.namaKelas}", style = MaterialTheme.typography.bodySmall, color = PrimaryBlue600)
                                Text(
                                    "Skor: ${FormatUtils.formatScore(item.nilai.skor)} | AAS: ${FormatUtils.formatScore(item.nilai.nilaiAsesmen)} • ${item.nilai.semester} ${item.nilai.tahunAjaran}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMono
                                )
                            }
                            if (canMutate) {
                                Row {
                                    IconButton(onClick = { editingNilai = item.nilai; showForm = true }) {
                                        Icon(Icons.Default.Edit, "Edit Nilai", tint = PrimaryBlue600)
                                    }
                                    IconButton(onClick = { deletingNilai = item.nilai }) {
                                        Icon(Icons.Default.Delete, "Hapus Nilai", tint = ClusterLowColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val groupedByStudent = remember(filteredDetails, data.siswaList, data.kelasList) {
                val siswaMap = data.siswaList.associateBy { it.siswaId }
                val kelasMap = data.kelasList.associateBy { it.kelasId }
                filteredDetails.groupBy { it.nilai.siswaId }.mapNotNull { (sId, list) ->
                    val s = siswaMap[sId] ?: return@mapNotNull null
                    AcademicDomainHelper.buildStudentSummary(s, kelasMap[s.kelasId], list)
                }.sortedByDescending { it.rataKeseluruhan ?: 0.0 }
            }

            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    SectionHeader(
                        title = "Rekap Rata-Rata Siswa",
                        subtitle = "${selectedSemester} ${selectedTahun} • Umum, Kejuruan & Asesmen Akhir"
                    )
                }
                item { FilterChipRow(taOptions, selectedTahun, { selectedTahun = it }) }
                item { FilterChipRow(semOptions, selectedSemester, { selectedSemester = it }) }
                if (groupedByStudent.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.Calculate, "Rekap Belum Tersedia", "Pilih periode yang memiliki data nilai.") }
                }
                items(groupedByStudent, key = { it.siswa.siswaId }) { sum ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(sum.siswa.nama, style = MaterialTheme.typography.titleMedium)
                                    Text("NIS ${sum.siswa.nis} • ${sum.kelas?.namaKelas ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = FormatUtils.formatScore(sum.rataKeseluruhan),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontFamily = JetBrainsMono,
                                    color = PrimaryBlue600,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Umum: ${FormatUtils.formatScore(sum.rataUmum)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono)
                                Text("Kejuruan: ${FormatUtils.formatScore(sum.rataKejuruan)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono)
                                Text("AAS: ${FormatUtils.formatScore(sum.rataAsesmen)}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NilaiFormDialog(
    initial: NilaiEntity?,
    siswaList: List<SiswaEntity>,
    mapelList: List<MataPelajaranEntity>,
    tahunAjaranList: List<TahunAjaranEntity>,
    semesterList: List<SemesterEntity>,
    defaultTahun: String,
    defaultSemester: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double, Double) -> Unit
) {
    var siswaId by remember { mutableStateOf(initial?.siswaId ?: siswaList.firstOrNull()?.siswaId ?: "") }
    var mapelId by remember { mutableStateOf(initial?.mapelId ?: mapelList.firstOrNull()?.mapelId ?: "") }
    var semester by remember { mutableStateOf(initial?.semester ?: defaultSemester) }
    var tahunAjaran by remember { mutableStateOf(initial?.tahunAjaran ?: defaultTahun) }
    var skorText by remember { mutableStateOf(initial?.skor?.toString() ?: "") }
    var aasText by remember { mutableStateOf(initial?.nilaiAsesmen?.toString() ?: "") }

    var expS by remember { mutableStateOf(false) }
    var expM by remember { mutableStateOf(false) }
    var expSem by remember { mutableStateOf(false) }
    var expTa by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Input Nilai Akademik" else "Edit Nilai Akademik") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExposedDropdownMenuBox(expanded = expS, onExpandedChange = { expS = !expS }) {
                    OutlinedTextField(
                        value = siswaList.find { it.siswaId == siswaId }?.let { "${it.nama} (${it.nis})" } ?: "Pilih Siswa",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Siswa") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expS) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expS, onDismissRequest = { expS = false }) {
                        siswaList.forEach { s ->
                            DropdownMenuItem(text = { Text("${s.nama} (${s.nis})") }, onClick = { siswaId = s.siswaId; expS = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = expM, onExpandedChange = { expM = !expM }) {
                    OutlinedTextField(
                        value = mapelList.find { it.mapelId == mapelId }?.nama ?: "Pilih Mata Pelajaran",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Mata Pelajaran") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expM) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expM, onDismissRequest = { expM = false }) {
                        mapelList.forEach { m ->
                            DropdownMenuItem(text = { Text(m.nama) }, onClick = { mapelId = m.mapelId; expM = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(expanded = expSem, onExpandedChange = { expSem = !expSem }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = semester,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Semester") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expSem) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expSem, onDismissRequest = { expSem = false }) {
                            semesterList.forEach { sem ->
                                DropdownMenuItem(text = { Text(sem.nama) }, onClick = { semester = sem.nama; expSem = false })
                            }
                        }
                    }
                    ExposedDropdownMenuBox(expanded = expTa, onExpandedChange = { expTa = !expTa }, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = tahunAjaran,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Tahun") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expTa) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expTa, onDismissRequest = { expTa = false }) {
                            tahunAjaranList.forEach { ta ->
                                DropdownMenuItem(text = { Text(ta.nama) }, onClick = { tahunAjaran = ta.nama; expTa = false })
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = skorText,
                    onValueChange = { skorText = it; localError = null },
                    label = { Text("Nilai Mapel (0 - 100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = aasText,
                    onValueChange = { aasText = it; localError = null },
                    label = { Text("Nilai Asesmen Akhir Semester (0 - 100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                localError?.let { Text(it, color = ClusterLowColor, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val skor = skorText.toDoubleOrNull()
                val aas = aasText.toDoubleOrNull()
                if (skor == null || aas == null || skor < 0.0 || skor > 100.0 || aas < 0.0 || aas > 100.0) {
                    localError = "Masukkan angka valid dalam rentang 0 sampai 100."
                } else {
                    onSave(siswaId, mapelId, semester, tahunAjaran, skor, aas)
                }
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

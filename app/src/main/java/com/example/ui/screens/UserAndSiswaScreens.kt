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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.presentation.AppDataSnapshot
import com.example.presentation.MainViewModel
import com.example.ui.components.*
import com.example.ui.theme.ClusterHighColor
import com.example.ui.theme.ClusterLowColor
import com.example.ui.theme.PrimaryBlue600

@Composable
fun UserManagementScreen(
    currentUser: UserEntity,
    data: AppDataSnapshot,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    if (UserRole.fromString(currentUser.role) != UserRole.ADMIN) {
        Box(modifier = modifier.fillMaxSize().padding(16.dp)) {
            EmptyStateCard(Icons.Default.Lock, "Akses Terbatas", "Halaman manajemen pengguna hanya tersedia untuk Administrator.")
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("Semua") }
    var editingUser by remember { mutableStateOf<UserEntity?>(null) }
    var showUserForm by remember { mutableStateOf(false) }
    var deletingUser by remember { mutableStateOf<UserEntity?>(null) }
    var showAssignDialog by remember { mutableStateOf(false) }

    val roleOptions = listOf("Semua", "ADMIN", "GURU", "WALI_KELAS", "SISWA")
    val filteredUsers = remember(data.users, search, roleFilter) {
        data.users.filter { u ->
            val matchRole = roleFilter == "Semua" || u.role == roleFilter
            val matchQuery = search.isBlank() ||
                u.nama.contains(search, ignoreCase = true) ||
                u.username.contains(search, ignoreCase = true) ||
                u.email.contains(search, ignoreCase = true)
            matchRole && matchQuery
        }
    }

    if (showUserForm) {
        UserFormDialog(
            initial = editingUser,
            onDismiss = { showUserForm = false; editingUser = null },
            onSave = { nama, username, email, role, pass, aktif ->
                viewModel.saveUser(editingUser?.uid, nama, username, email, role, pass, aktif) {
                    showUserForm = false
                    editingUser = null
                }
            }
        )
    }

    if (showAssignDialog) {
        GuruAssignmentDialog(
            guruList = data.users.filter { UserRole.fromString(it.role) == UserRole.GURU },
            mapelList = data.mapelList,
            kelasList = data.kelasList,
            onDismiss = { showAssignDialog = false },
            onSave = { gUid, mId, kId ->
                viewModel.saveGuruPengampu(gUid, mId, kId) { showAssignDialog = false }
            }
        )
    }

    deletingUser?.let { target ->
        ConfirmDeleteDialog(
            title = "Hapus Akun Pengguna",
            message = "Yakin menghapus akun ${target.nama} (@${target.username})?",
            onConfirm = {
                viewModel.deleteUser(target.uid)
                deletingUser = null
            },
            onDismiss = { deletingUser = null }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Daftar Akun") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Penugasan Guru") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader("Akun Pengguna", "${filteredUsers.size} akun ditemukan")
                        Button(
                            onClick = { editingUser = null; showUserForm = true },
                            modifier = Modifier.testTag("add_user_button")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tambah")
                        }
                    }
                }
                item {
                    SearchBarField(search, { search = it }, "Cari nama, username, atau email...")
                }
                item {
                    FilterChipRow(roleOptions, roleFilter, { roleFilter = it })
                }
                if (filteredUsers.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.PersonSearch, "Tidak Ada Data", "Belum ada akun sesuai filter pencarian.") }
                }
                items(filteredUsers, key = { it.uid }) { u ->
                    val role = UserRole.fromString(u.role)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RoleBadge(role)
                                    Text(
                                        text = if (u.statusAktif) "Aktif" else "Non-Aktif",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (u.statusAktif) ClusterHighColor else ClusterLowColor
                                    )
                                }
                                Text(u.nama, style = MaterialTheme.typography.titleMedium)
                                Text("@${u.username} • ${u.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row {
                                IconButton(onClick = { editingUser = u; showUserForm = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Ubah Pengguna", tint = PrimaryBlue600)
                                }
                                if (u.uid != currentUser.uid) {
                                    IconButton(onClick = { deletingUser = u }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Hapus Pengguna", tint = ClusterLowColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader("Kewenangan Guru", "Menentukan mapel dan kelas yang dapat dinilai guru")
                        Button(onClick = { showAssignDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tugas")
                        }
                    }
                }
                if (data.guruPengampuList.isEmpty()) {
                    item { EmptyStateCard(Icons.Default.AssignmentInd, "Belum Ada Penugasan", "Tambahkan penugasan mengajar guru.") }
                }
                items(data.guruPengampuList, key = { it.id }) { gp ->
                    val guru = data.users.find { it.uid == gp.guruUid }?.nama ?: gp.guruUid
                    val mapel = data.mapelList.find { it.mapelId == gp.mapelId }?.nama ?: gp.mapelId
                    val kelas = data.kelasList.find { it.kelasId == gp.kelasId }?.namaKelas ?: gp.kelasId
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(guru, style = MaterialTheme.typography.titleMedium)
                                Text("$mapel • Kelas $kelas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { viewModel.deleteGuruPengampu(gp.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus Penugasan", tint = ClusterLowColor)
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
private fun UserFormDialog(
    initial: UserEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, UserRole, String?, Boolean) -> Unit
) {
    var nama by remember { mutableStateOf(initial?.nama ?: "") }
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var selectedRole by remember { mutableStateOf(initial?.let { UserRole.fromString(it.role) } ?: UserRole.GURU) }
    var password by remember { mutableStateOf("") }
    var statusAktif by remember { mutableStateOf(initial?.statusAktif ?: true) }
    var roleExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Akun Pengguna" else "Ubah Akun Pengguna") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Lengkap") }, singleLine = true)
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = roleExpanded, onExpandedChange = { roleExpanded = !roleExpanded }) {
                    OutlinedTextField(
                        value = selectedRole.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Role Pengguna") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(roleExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = roleExpanded, onDismissRequest = { roleExpanded = false }) {
                        UserRole.entries.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r.displayName) },
                                onClick = { selectedRole = r; roleExpanded = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (initial == null) "Password" else "Password Baru (opsional)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Status Akun Aktif", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = statusAktif, onCheckedChange = { statusAktif = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(nama, username, email, selectedRole, password.ifBlank { null }, statusAktif) }) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuruAssignmentDialog(
    guruList: List<UserEntity>,
    mapelList: List<MataPelajaranEntity>,
    kelasList: List<KelasEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var guruUid by remember { mutableStateOf(guruList.firstOrNull()?.uid ?: "") }
    var mapelId by remember { mutableStateOf(mapelList.firstOrNull()?.mapelId ?: "") }
    var kelasId by remember { mutableStateOf(kelasList.firstOrNull()?.kelasId ?: "") }
    var expG by remember { mutableStateOf(false) }
    var expM by remember { mutableStateOf(false) }
    var expK by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Penugasan Guru Mengajar") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExposedDropdownMenuBox(expanded = expG, onExpandedChange = { expG = !expG }) {
                    OutlinedTextField(
                        value = guruList.find { it.uid == guruUid }?.nama ?: "Pilih Guru",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Guru") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expG) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expG, onDismissRequest = { expG = false }) {
                        guruList.forEach { g ->
                            DropdownMenuItem(text = { Text(g.nama) }, onClick = { guruUid = g.uid; expG = false })
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = expM, onExpandedChange = { expM = !expM }) {
                    OutlinedTextField(
                        value = mapelList.find { it.mapelId == mapelId }?.nama ?: "Pilih Mapel",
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
                ExposedDropdownMenuBox(expanded = expK, onExpandedChange = { expK = !expK }) {
                    OutlinedTextField(
                        value = kelasList.find { it.kelasId == kelasId }?.namaKelas ?: "Pilih Kelas",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kelas") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expK) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expK, onDismissRequest = { expK = false }) {
                        kelasList.forEach { k ->
                            DropdownMenuItem(text = { Text(k.namaKelas) }, onClick = { kelasId = k.kelasId; expK = false })
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(guruUid, mapelId, kelasId) }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun SiswaManagementScreen(
    currentUser: UserEntity,
    data: AppDataSnapshot,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val role = UserRole.fromString(currentUser.role)
    val canEdit = role == UserRole.ADMIN

    val scopedSiswa = remember(data.siswaList, data.kelasList, data.guruPengampuList, currentUser) {
        when (role) {
            UserRole.ADMIN -> data.siswaList
            UserRole.WALI_KELAS -> {
                val waliKelasIds = data.kelasList.filter { it.waliKelasId == currentUser.uid }.map { it.kelasId }.toSet()
                data.siswaList.filter { it.kelasId in waliKelasIds }
            }
            UserRole.GURU -> {
                val guruKelasIds = data.guruPengampuList.filter { it.guruUid == currentUser.uid }.map { it.kelasId }.toSet()
                data.siswaList.filter { it.kelasId in guruKelasIds }
            }
            UserRole.SISWA -> data.siswaList.filter { it.uidAkun == currentUser.uid }
        }
    }

    var search by remember { mutableStateOf("") }
    var kelasFilter by remember { mutableStateOf("Semua") }
    var jurusanFilter by remember { mutableStateOf("Semua") }
    var detailSiswa by remember { mutableStateOf<SiswaEntity?>(null) }
    var editingSiswa by remember { mutableStateOf<SiswaEntity?>(null) }
    var showSiswaForm by remember { mutableStateOf(false) }
    var deletingSiswa by remember { mutableStateOf<SiswaEntity?>(null) }

    val kelasNames = remember(data.kelasList) { listOf("Semua") + data.kelasList.map { it.namaKelas } }
    val jurusanNames = remember(data.jurusanList) { listOf("Semua") + data.jurusanList.map { it.nama } }

    val filtered = remember(scopedSiswa, data.kelasList, search, kelasFilter, jurusanFilter) {
        scopedSiswa.filter { s ->
            val kName = data.kelasList.find { it.kelasId == s.kelasId }?.namaKelas ?: ""
            val matchK = kelasFilter == "Semua" || kName == kelasFilter
            val matchJ = jurusanFilter == "Semua" || s.jurusan == jurusanFilter
            val matchQ = search.isBlank() || s.nama.contains(search, ignoreCase = true) || s.nis.contains(search, ignoreCase = true)
            matchK && matchJ && matchQ
        }
    }

    detailSiswa?.let { s ->
        val kelas = data.kelasList.find { it.kelasId == s.kelasId }
        AlertDialog(
            onDismissRequest = { detailSiswa = null },
            title = { Text("Detail Data Siswa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Nama: ${s.nama}", fontWeight = FontWeight.SemiBold)
                    Text("NIS: ${s.nis}")
                    Text("Jenis Kelamin: ${s.jenisKelamin}")
                    Text("Kelas: ${kelas?.namaKelas ?: "-"} (Tingkat ${kelas?.tingkat ?: "-"})")
                    Text("Jurusan: ${s.jurusan}")
                    Text("Tahun Ajaran: ${s.tahunAjaran}")
                    val akun = data.users.find { it.uid == s.uidAkun }
                    Text("Akun Terhubung: ${akun?.let { "@${it.username}" } ?: "Belum ditautkan"}")
                }
            },
            confirmButton = { TextButton(onClick = { detailSiswa = null }) { Text("Tutup") } }
        )
    }

    if (showSiswaForm) {
        SiswaFormDialog(
            initial = editingSiswa,
            kelasList = data.kelasList,
            tahunAjaranList = data.tahunAjaranList,
            siswaUsers = data.users.filter { UserRole.fromString(it.role) == UserRole.SISWA },
            onDismiss = { showSiswaForm = false; editingSiswa = null },
            onSave = { nis, nama, jk, kelasId, jurusan, ta, uidAkun ->
                viewModel.saveSiswa(editingSiswa?.siswaId, nis, nama, jk, kelasId, jurusan, ta, uidAkun) {
                    showSiswaForm = false
                    editingSiswa = null
                }
            }
        )
    }

    deletingSiswa?.let { s ->
        ConfirmDeleteDialog(
            title = "Hapus Data Siswa",
            message = "Apakah Anda yakin ingin menghapus data siswa ${s.nama} (NIS ${s.nis})?",
            onConfirm = { viewModel.deleteSiswa(s.siswaId); deletingSiswa = null },
            onDismiss = { deletingSiswa = null }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader("Data Siswa", "${filtered.size} siswa ditampilkan")
                if (canEdit) {
                    Button(
                        onClick = { editingSiswa = null; showSiswaForm = true },
                        modifier = Modifier.testTag("add_siswa_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Siswa")
                    }
                }
            }
        }
        item { SearchBarField(search, { search = it }, "Cari NIS atau nama siswa...") }
        item { FilterChipRow(kelasNames, kelasFilter, { kelasFilter = it }) }
        item { FilterChipRow(jurusanNames, jurusanFilter, { jurusanFilter = it }) }

        if (filtered.isEmpty()) {
            item { EmptyStateCard(Icons.Default.Groups, "Data Siswa Kosong", "Belum ada siswa yang sesuai dengan filter atau kewenangan Anda.") }
        }
        items(filtered, key = { it.siswaId }) { s ->
            val kName = data.kelasList.find { it.kelasId == s.kelasId }?.namaKelas ?: "-"
            Card(
                onClick = { detailSiswa = s },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(s.nama, style = MaterialTheme.typography.titleMedium)
                        Text("NIS ${s.nis} • $kName", style = MaterialTheme.typography.bodySmall, color = PrimaryBlue600)
                        Text(s.jurusan, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (canEdit) {
                        Row {
                            IconButton(onClick = { editingSiswa = s; showSiswaForm = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Siswa", tint = PrimaryBlue600)
                            }
                            IconButton(onClick = { deletingSiswa = s }) {
                                Icon(Icons.Default.Delete, contentDescription = "Hapus Siswa", tint = ClusterLowColor)
                            }
                        }
                    } else {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Detail")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SiswaFormDialog(
    initial: SiswaEntity?,
    kelasList: List<KelasEntity>,
    tahunAjaranList: List<TahunAjaranEntity>,
    siswaUsers: List<UserEntity>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    var nis by remember { mutableStateOf(initial?.nis ?: "") }
    var nama by remember { mutableStateOf(initial?.nama ?: "") }
    var jk by remember { mutableStateOf(initial?.jenisKelamin ?: "Laki-laki") }
    var selectedKelasId by remember { mutableStateOf(initial?.kelasId ?: kelasList.firstOrNull()?.kelasId ?: "") }
    var tahunAjaran by remember { mutableStateOf(initial?.tahunAjaran ?: tahunAjaranList.firstOrNull { it.aktif }?.nama ?: "2025/2026") }
    var selectedUid by remember { mutableStateOf(initial?.uidAkun ?: "") }

    var expKelas by remember { mutableStateOf(false) }
    var expAkun by remember { mutableStateOf(false) }

    val selectedKelasObj = kelasList.find { it.kelasId == selectedKelasId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Data Siswa" else "Edit Data Siswa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = nis, onValueChange = { nis = it }, label = { Text("NIS") }, singleLine = true)
                OutlinedTextField(value = nama, onValueChange = { nama = it }, label = { Text("Nama Lengkap") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = jk == "Laki-laki", onClick = { jk = "Laki-laki" }, label = { Text("Laki-laki") })
                    FilterChip(selected = jk == "Perempuan", onClick = { jk = "Perempuan" }, label = { Text("Perempuan") })
                }
                ExposedDropdownMenuBox(expanded = expKelas, onExpandedChange = { expKelas = !expKelas }) {
                    OutlinedTextField(
                        value = selectedKelasObj?.let { "${it.namaKelas} (${it.jurusan})" } ?: "Pilih Kelas",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kelas & Jurusan") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expKelas) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expKelas, onDismissRequest = { expKelas = false }) {
                        kelasList.forEach { k ->
                            DropdownMenuItem(
                                text = { Text("${k.namaKelas} - ${k.jurusan}") },
                                onClick = { selectedKelasId = k.kelasId; expKelas = false }
                            )
                        }
                    }
                }
                OutlinedTextField(value = tahunAjaran, onValueChange = { tahunAjaran = it }, label = { Text("Tahun Ajaran") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = expAkun, onExpandedChange = { expAkun = !expAkun }) {
                    OutlinedTextField(
                        value = siswaUsers.find { it.uid == selectedUid }?.let { "${it.nama} (@${it.username})" } ?: "Tanpa Akun Login",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tautkan Akun Siswa (opsional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expAkun) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expAkun, onDismissRequest = { expAkun = false }) {
                        DropdownMenuItem(text = { Text("Tanpa Akun") }, onClick = { selectedUid = ""; expAkun = false })
                        siswaUsers.forEach { u ->
                            DropdownMenuItem(
                                text = { Text("${u.nama} (@${u.username})") },
                                onClick = { selectedUid = u.uid; expAkun = false }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val jurusan = selectedKelasObj?.jurusan ?: "Rekayasa Perangkat Lunak"
                    onSave(nis, nama, jk, selectedKelasId, jurusan, tahunAjaran, selectedUid)
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

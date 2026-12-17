package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AcademicDomainHelper
import com.example.model.ClusterLabel
import com.example.model.UserEntity
import com.example.model.UserRole
import com.example.navigation.AppRoutes
import com.example.presentation.AppDataSnapshot
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.utils.FormatUtils
import kotlinx.coroutines.launch

data class RoleMenuItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val showInBottomBar: Boolean = false
)

fun roleMenuItems(role: UserRole): List<RoleMenuItem> = when (role) {
    UserRole.ADMIN -> listOf(
        RoleMenuItem(AppRoutes.DASHBOARD, "Dashboard", Icons.Default.Dashboard, true),
        RoleMenuItem(AppRoutes.USERS, "Kelola Akun", Icons.Default.ManageAccounts, false),
        RoleMenuItem(AppRoutes.SISWA, "Data Siswa", Icons.Default.Groups, true),
        RoleMenuItem(AppRoutes.KELAS, "Kelas & Jurusan", Icons.Default.Class, false),
        RoleMenuItem(AppRoutes.MAPEL, "Mata Pelajaran", Icons.Default.MenuBook, false),
        RoleMenuItem(AppRoutes.NILAI, "Nilai Akademik", Icons.Default.Grade, true),
        RoleMenuItem(AppRoutes.CLUSTERING_PROCESS, "Proses K-Means", Icons.Default.Hub, false),
        RoleMenuItem(AppRoutes.CLUSTERING_RESULT, "Hasil Clustering", Icons.Default.Analytics, true),
        RoleMenuItem(AppRoutes.CLUSTERING_HISTORY, "Riwayat Clustering", Icons.Default.History, false),
        RoleMenuItem(AppRoutes.REPORTS, "Laporan Akademik", Icons.Default.PictureAsPdf, false),
        RoleMenuItem(AppRoutes.PROFILE, "Profil Saya", Icons.Default.Person, false),
        RoleMenuItem(AppRoutes.ACCOUNT_SETTINGS, "Pengaturan Akun", Icons.Default.Settings, false)
    )
    UserRole.GURU -> listOf(
        RoleMenuItem(AppRoutes.DASHBOARD, "Dashboard", Icons.Default.Dashboard, true),
        RoleMenuItem(AppRoutes.SISWA, "Data Siswa", Icons.Default.Groups, true),
        RoleMenuItem(AppRoutes.NILAI, "Nilai Akademik", Icons.Default.Grade, true),
        RoleMenuItem(AppRoutes.ACHIEVEMENT, "Info Akademik", Icons.Default.Insights, false),
        RoleMenuItem(AppRoutes.REPORTS, "Laporan", Icons.Default.PictureAsPdf, true),
        RoleMenuItem(AppRoutes.PROFILE, "Profil Saya", Icons.Default.Person, false),
        RoleMenuItem(AppRoutes.ACCOUNT_SETTINGS, "Pengaturan Akun", Icons.Default.Settings, false)
    )
    UserRole.WALI_KELAS -> listOf(
        RoleMenuItem(AppRoutes.DASHBOARD, "Dashboard", Icons.Default.Dashboard, true),
        RoleMenuItem(AppRoutes.SISWA, "Siswa Kelas", Icons.Default.Groups, false),
        RoleMenuItem(AppRoutes.NILAI, "Rekap Nilai", Icons.Default.Grade, true),
        RoleMenuItem(AppRoutes.CLUSTERING_PROCESS, "Proses K-Means", Icons.Default.Hub, false),
        RoleMenuItem(AppRoutes.CLUSTERING_RESULT, "Hasil Clustering", Icons.Default.Analytics, true),
        RoleMenuItem(AppRoutes.CLUSTERING_HISTORY, "Riwayat", Icons.Default.History, false),
        RoleMenuItem(AppRoutes.ACHIEVEMENT, "Pencapaian Siswa", Icons.Default.Insights, false),
        RoleMenuItem(AppRoutes.REPORTS, "Laporan Kelas", Icons.Default.PictureAsPdf, true),
        RoleMenuItem(AppRoutes.PROFILE, "Profil Saya", Icons.Default.Person, false),
        RoleMenuItem(AppRoutes.ACCOUNT_SETTINGS, "Pengaturan Akun", Icons.Default.Settings, false)
    )
    UserRole.SISWA -> listOf(
        RoleMenuItem(AppRoutes.DASHBOARD, "Dashboard", Icons.Default.Dashboard, true),
        RoleMenuItem(AppRoutes.PROFILE, "Profil Siswa", Icons.Default.Person, false),
        RoleMenuItem(AppRoutes.NILAI, "Nilai Saya", Icons.Default.Grade, true),
        RoleMenuItem(AppRoutes.REPORTS, "Raport Digital", Icons.Default.PictureAsPdf, true),
        RoleMenuItem(AppRoutes.ACHIEVEMENT, "Pencapaian", Icons.Default.EmojiEvents, true),
        RoleMenuItem(AppRoutes.ACCOUNT_SETTINGS, "Pengaturan Akun", Icons.Default.Settings, false)
    )
}

@Composable
fun RoleAdaptiveScaffold(
    user: UserEntity,
    currentRoute: String,
    title: String,
    subtitle: String? = null,
    onNavigate: (String) -> Unit,
    onLogoutClick: () -> Unit,
    floatingActionButton: @Composable () -> Unit = {},
    snackbarHostState: SnackbarHostState,
    content: @Composable (PaddingValues) -> Unit
) {
    val role = UserRole.fromString(user.role)
    val items = remember(role) { roleMenuItems(role) }
    val bottomItems = remember(items) { items.filter { it.showInBottomBar } }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showLogoutConfirm by remember { mutableStateOf(false) }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = PrimaryBlue600) },
            title = { Text("Konfirmasi Keluar") },
            text = { Text("Apakah Anda yakin ingin keluar dari sesi ${user.nama}?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogoutClick()
                    },
                    modifier = Modifier.testTag("confirm_logout_button")
                ) { Text("Keluar") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text("Batal") }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.widthIn(max = 310.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Navy900, DarkBlue800)))
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_logo_sekolah),
                            contentDescription = "Logo SMK Media Teknologi",
                            modifier = Modifier.size(56.dp),
                            contentScale = ContentScale.Fit
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RoleBadge(role = role)
                            Text(user.nama, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(
                                "@${user.username} • ${user.email}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    LazyColumn {
                        items(items) { item ->
                            NavigationDrawerItem(
                                label = { Text(item.label) },
                                selected = currentRoute == item.route,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onNavigate(item.route)
                                },
                                icon = { Icon(item.icon, contentDescription = null) },
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 2.dp)
                                    .testTag("drawer_item_${item.route}")
                            )
                        }
                    }
                }
                HorizontalDivider()
                NavigationDrawerItem(
                    label = { Text("Keluar Akun", color = ClusterLowColor) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        showLogoutConfirm = true
                    },
                    icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ClusterLowColor) },
                    modifier = Modifier
                        .padding(12.dp)
                        .testTag("drawer_logout_button")
                )
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 700.dp

            Scaffold(
                topBar = {
                    RaportTopAppBar(
                        title = title,
                        subtitle = subtitle,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        actions = {
                            IconButton(
                                onClick = { onNavigate(AppRoutes.PROFILE) },
                                modifier = Modifier.testTag("topbar_profile_button")
                            ) {
                                Icon(Icons.Default.AccountCircle, contentDescription = "Profil Saya")
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isWide && bottomItems.isNotEmpty()) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            bottomItems.forEach { item ->
                                NavigationBarItem(
                                    selected = currentRoute == item.route,
                                    onClick = { onNavigate(item.route) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = {
                                        Text(
                                            item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("bottom_nav_${item.route}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = floatingActionButton,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            bottomItems.forEach { item ->
                                NavigationRailItem(
                                    selected = currentRoute == item.route,
                                    onClick = { onNavigate(item.route) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1) }
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            content(PaddingValues(0.dp))
                        }
                    }
                } else {
                    content(innerPadding)
                }
            }
        }
    }
}

@Composable
fun DashboardScreenContent(
    user: UserEntity,
    data: AppDataSnapshot,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val role = UserRole.fromString(user.role)
    when (role) {
        UserRole.ADMIN -> AdminDashboard(user, data, onNavigate, modifier)
        UserRole.GURU -> GuruDashboard(user, data, onNavigate, modifier)
        UserRole.WALI_KELAS -> WaliKelasDashboard(user, data, onNavigate, modifier)
        UserRole.SISWA -> SiswaDashboard(user, data, onNavigate, modifier)
    }
}

@Composable
private fun HeroGreetingCard(
    user: UserEntity,
    role: UserRole,
    periodLabel: String,
    extraLine: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Navy900)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Navy900, DarkBlue800, PrimaryBlue600.copy(alpha = 0.78f))))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_logo_sekolah),
                        contentDescription = "Logo SMK Media Teknologi",
                        modifier = Modifier.size(34.dp),
                        contentScale = ContentScale.Fit
                    )
                    RoleBadge(role = role)
                }
                Text(periodLabel, style = MaterialTheme.typography.labelMedium, color = Color(0xFFBFDBFE))
            }
            Text("Halo, ${user.nama}", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(extraLine, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun AdminDashboard(
    user: UserEntity,
    data: AppDataSnapshot,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalGuru = data.users.count { UserRole.fromString(it.role) == UserRole.GURU }
    val totalWali = data.users.count { UserRole.fromString(it.role) == UserRole.WALI_KELAS }
    val latestSession = data.sesiClusteringList.firstOrNull()
    val latestHasil = if (latestSession != null) data.allHasilClustering.filter { it.sesiId == latestSession.sesiId } else emptyList()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroGreetingCard(
                user = user,
                role = UserRole.ADMIN,
                periodLabel = "${data.activeSemester} ${data.activeTahunAjaran}",
                extraLine = "Panel kendali penuh data akademik, akun pengguna, dan analisis K-Means Clustering SMK Media Teknologi."
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMetricCard("Total Siswa", "${data.siswaList.size}", Icons.Default.Groups, PrimaryBlue600, modifier = Modifier.weight(1f)) {
                        onNavigate(AppRoutes.SISWA)
                    }
                    StatMetricCard("Total Guru", "$totalGuru", Icons.Default.School, DarkBlue800, modifier = Modifier.weight(1f)) {
                        onNavigate(AppRoutes.USERS)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMetricCard("Wali Kelas", "$totalWali", Icons.Default.SupervisorAccount, InfoBlue, modifier = Modifier.weight(1f)) {
                        onNavigate(AppRoutes.USERS)
                    }
                    StatMetricCard("Total Kelas", "${data.kelasList.size}", Icons.Default.Class, ClusterMediumColor, modifier = Modifier.weight(1f)) {
                        onNavigate(AppRoutes.KELAS)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatMetricCard("Mata Pelajaran", "${data.mapelList.size}", Icons.Default.MenuBook, ClusterHighColor, modifier = Modifier.weight(1f)) {
                        onNavigate(AppRoutes.MAPEL)
                    }
                    StatMetricCard("Nilai Tersimpan", "${data.nilaiList.size}", Icons.Default.Grade, PrimaryBlue600, modifier = Modifier.weight(1f)) {
                        onNavigate(AppRoutes.NILAI)
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = "Ringkasan Hasil Clustering",
                            subtitle = if (latestSession != null) "${latestSession.semester} ${latestSession.tahunAjaran} • Tingkat ${latestSession.tingkat}" else "Belum ada proses clustering dijalankan"
                        )
                    }
                    if (latestSession != null) {
                        ClusterDistributionDonut(
                            highCount = latestHasil.count { it.label == ClusterLabel.TINGGI.label },
                            mediumCount = latestHasil.count { it.label == ClusterLabel.SEDANG.label },
                            lowCount = latestHasil.count { it.label == ClusterLabel.RENDAH.label }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onNavigate(AppRoutes.CLUSTERING_RESULT) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Lihat Detail") }
                            OutlinedButton(
                                onClick = { onNavigate(AppRoutes.CLUSTERING_PROCESS) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Proses Baru") }
                        }
                    } else {
                        Button(
                            onClick = { onNavigate(AppRoutes.CLUSTERING_PROCESS) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Hub, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Jalankan K-Means Clustering Sekarang")
                        }
                    }
                }
            }
        }
        item {
            SectionHeader("Aktivitas Terbaru", "Log perubahan data akademik dan clustering")
        }
        items(data.aktivitasList.take(5)) { log ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.judul, style = MaterialTheme.typography.labelLarge)
                        Text(FormatUtils.formatDateTime(log.timestamp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(log.deskripsi, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun GuruDashboard(
    user: UserEntity,
    data: AppDataSnapshot,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val myAssignments = data.guruPengampuList.filter { it.guruUid == user.uid }
    val myKelasIds = myAssignments.map { it.kelasId }.toSet()
    val myMapelIds = myAssignments.map { it.mapelId }.toSet()
    val mySiswa = data.siswaList.filter { it.kelasId in myKelasIds }
    val myNilai = data.nilaiList.filter { it.mapelId in myMapelIds && it.siswaId in mySiswa.map { s -> s.siswaId }.toSet() }
    val avgScore = if (myNilai.isNotEmpty()) myNilai.map { it.skor }.average() else null
    val myMapelNames = data.mapelList.filter { it.mapelId in myMapelIds }.joinToString(", ") { it.nama }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroGreetingCard(
                user = user,
                role = UserRole.GURU,
                periodLabel = "${data.activeSemester} ${data.activeTahunAjaran}",
                extraLine = if (myMapelNames.isBlank()) "Belum ada mata pelajaran yang ditugaskan oleh Admin." else "Pengampu: $myMapelNames"
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatMetricCard("Siswa Diajar", "${mySiswa.size}", Icons.Default.Groups, PrimaryBlue600, modifier = Modifier.weight(1f)) {
                    onNavigate(AppRoutes.SISWA)
                }
                StatMetricCard("Kelas Diajar", "${myKelasIds.size}", Icons.Default.Class, DarkBlue800, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatMetricCard("Mata Pelajaran", "${myMapelIds.size}", Icons.Default.MenuBook, ClusterHighColor, modifier = Modifier.weight(1f))
                StatMetricCard("Rata-Rata Nilai", FormatUtils.formatScore(avgScore), Icons.Default.Grade, ClusterMediumColor, modifier = Modifier.weight(1f)) {
                    onNavigate(AppRoutes.NILAI)
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader("Aksi Cepat Guru", "Kelola nilai dan pantau pencapaian akademik siswa binaan")
                    Button(onClick = { onNavigate(AppRoutes.NILAI) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.EditNote, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Input & Kelola Nilai Siswa")
                    }
                    OutlinedButton(onClick = { onNavigate(AppRoutes.ACHIEVEMENT) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Insights, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lihat Informasi Pencapaian Akademik")
                    }
                }
            }
        }
    }
}

@Composable
private fun WaliKelasDashboard(
    user: UserEntity,
    data: AppDataSnapshot,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val myKelas = data.kelasList.filter { it.waliKelasId == user.uid }
    val myKelasIds = myKelas.map { it.kelasId }.toSet()
    val mySiswa = data.siswaList.filter { it.kelasId in myKelasIds }
    val mySiswaIds = mySiswa.map { it.siswaId }.toSet()
    val myNilai = data.nilaiList.filter {
        it.siswaId in mySiswaIds &&
            it.semester == data.activeSemester &&
            it.tahunAjaran == data.activeTahunAjaran
    }
    val avgClass = if (myNilai.isNotEmpty()) myNilai.map { it.skor }.average() else null
    val latestSession = data.sesiClusteringList.firstOrNull()
    val classHasil = if (latestSession != null) {
        data.allHasilClustering.filter { it.sesiId == latestSession.sesiId && it.siswaId in mySiswaIds }
    } else emptyList()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            val kelasLabel = myKelas.joinToString(", ") { it.namaKelas }.ifBlank { "Belum ditugaskan" }
            HeroGreetingCard(
                user = user,
                role = UserRole.WALI_KELAS,
                periodLabel = "${data.activeSemester} ${data.activeTahunAjaran}",
                extraLine = "Wali Kelas: $kelasLabel • Pemantauan akademik dan analisis K-Means siswa kelas."
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatMetricCard("Siswa di Kelas", "${mySiswa.size}", Icons.Default.Groups, PrimaryBlue600, modifier = Modifier.weight(1f)) {
                    onNavigate(AppRoutes.SISWA)
                }
                StatMetricCard("Rata-Rata Kelas", FormatUtils.formatScore(avgClass), Icons.Default.Grade, ClusterHighColor, modifier = Modifier.weight(1f)) {
                    onNavigate(AppRoutes.NILAI)
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Distribusi Pencapaian Kelas",
                        subtitle = if (classHasil.isNotEmpty()) "Berdasarkan sesi clustering terbaru" else "Belum ada hasil clustering untuk kelas ini"
                    )
                    if (classHasil.isNotEmpty()) {
                        ClusterDistributionDonut(
                            highCount = classHasil.count { it.label == ClusterLabel.TINGGI.label },
                            mediumCount = classHasil.count { it.label == ClusterLabel.SEDANG.label },
                            lowCount = classHasil.count { it.label == ClusterLabel.RENDAH.label }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onNavigate(AppRoutes.CLUSTERING_PROCESS) }, modifier = Modifier.weight(1f)) {
                            Text("Jalankan K-Means")
                        }
                        OutlinedButton(onClick = { onNavigate(AppRoutes.REPORTS) }, modifier = Modifier.weight(1f)) {
                            Text("Laporan Kelas")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SiswaDashboard(
    user: UserEntity,
    data: AppDataSnapshot,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val mySiswa = data.siswaList.firstOrNull { it.uidAkun == user.uid }
    val myKelas = data.kelasList.firstOrNull { it.kelasId == mySiswa?.kelasId }
    val myDetails = if (mySiswa != null) {
        AcademicDomainHelper.buildNilaiDetails(
            nilaiList = data.nilaiList.filter {
                it.siswaId == mySiswa.siswaId &&
                    it.semester == data.activeSemester &&
                    it.tahunAjaran == data.activeTahunAjaran
            },
            siswaList = listOf(mySiswa),
            kelasList = data.kelasList,
            mapelList = data.mapelList
        )
    } else emptyList()
    val summary = mySiswa?.let { AcademicDomainHelper.buildStudentSummary(it, myKelas, myDetails) }
    val latestCluster = mySiswa?.let { s ->
        val latestSesi = data.sesiClusteringList.firstOrNull()
        latestSesi?.let { sesi ->
            data.allHasilClustering.firstOrNull { it.sesiId == sesi.sesiId && it.siswaId == s.siswaId }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroGreetingCard(
                user = user,
                role = UserRole.SISWA,
                periodLabel = "${data.activeSemester} ${data.activeTahunAjaran}",
                extraLine = if (mySiswa != null) "NIS: ${mySiswa.nis} • ${myKelas?.namaKelas ?: "-"} • ${mySiswa.jurusan}" else "Data profil siswa belum ditautkan oleh Administrator."
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatMetricCard("Rata-Rata Nilai", FormatUtils.formatScore(summary?.rataKeseluruhan), Icons.Default.Grade, PrimaryBlue600, modifier = Modifier.weight(1f)) {
                    onNavigate(AppRoutes.NILAI)
                }
                StatMetricCard("Jumlah Mapel", "${myDetails.size}", Icons.Default.MenuBook, DarkBlue800, modifier = Modifier.weight(1f))
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader("Status Pencapaian Akademik", "Hasil analisis K-Means Clustering pribadi")
                    if (latestCluster != null) {
                        ClusterBadge(label = latestCluster.label)
                        Text(
                            text = ClusterLabel.fromString(latestCluster.label).description,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            text = "Belum ada hasil clustering untuk periode aktif ini.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    InfoBannerCard(
                        title = "Catatan Evaluasi",
                        body = "Hasil clustering hanya menjadi informasi pendukung evaluasi dan pembinaan akademik, bukan penentu kelulusan siswa."
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onNavigate(AppRoutes.NILAI) }, modifier = Modifier.weight(1f)) {
                            Text("Nilai Saya")
                        }
                        OutlinedButton(onClick = { onNavigate(AppRoutes.REPORTS) }, modifier = Modifier.weight(1f)) {
                            Text("Raport PDF")
                        }
                    }
                }
            }
        }
    }
}

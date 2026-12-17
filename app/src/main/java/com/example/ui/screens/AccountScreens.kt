package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.UserEntity
import com.example.model.UserRole
import com.example.presentation.AppDataSnapshot
import com.example.presentation.MainViewModel
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ClusterHighColor
import com.example.ui.theme.ClusterLowColor
import com.example.ui.theme.PrimaryBlue600

@Composable
fun ProfileScreen(
    user: UserEntity,
    data: AppDataSnapshot,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val role = UserRole.fromString(user.role)
    val linkedSiswa = data.siswaList.firstOrNull { it.uidAkun == user.uid }
    val linkedKelas = data.kelasList.firstOrNull { it.kelasId == linkedSiswa?.kelasId }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(52.dp), tint = PrimaryBlue600)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(user.nama, style = MaterialTheme.typography.headlineSmall)
                        RoleBadge(role)
                    }
                }
                HorizontalDivider()
                ProfileInfoRow("Username", "@${user.username}")
                ProfileInfoRow("Email", user.email)
                ProfileInfoRow("Status Akun", if (user.statusAktif) "Aktif" else "Non-Aktif")
                ProfileInfoRow("Verifikasi Email", if (user.emailTerverifikasi) "Terverifikasi" else "Belum Verifikasi")
            }
        }

        if (linkedSiswa != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader("Identitas Akademik Siswa")
                    ProfileInfoRow("NIS", linkedSiswa.nis)
                    ProfileInfoRow("Nama Lengkap", linkedSiswa.nama)
                    ProfileInfoRow("Kelas", linkedKelas?.namaKelas ?: "-")
                    ProfileInfoRow("Jurusan", linkedSiswa.jurusan)
                    ProfileInfoRow("Tahun Ajaran", linkedSiswa.tahunAjaran)
                }
            }
        }

        Button(
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_account_settings_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Settings, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Pengaturan Akun (Username, Email & Password)")
        }
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun AccountSettingsScreen(
    user: UserEntity,
    viewModel: MainViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var newUsername by remember(user.username) { mutableStateOf(user.username) }
    var newEmail by remember(user.email) { mutableStateOf(user.email) }
    var emailReauthPassword by remember { mutableStateOf("") }

    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Keluar dari Akun") },
            text = { Text("Anda yakin ingin keluar dari Raport Digital?") },
            confirmButton = {
                Button(onClick = { showLogoutConfirm = false; onLogout() }) { Text("Keluar") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text("Batal") }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Informasi Akun
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeader("Informasi Akun")
                ProfileInfoRow("Nama Lengkap", user.nama)
                ProfileInfoRow("Username Saat Ini", "@${user.username}")
                ProfileInfoRow("Email Saat Ini", user.email)
                ProfileInfoRow("Role", UserRole.fromString(user.role).displayName)
                ProfileInfoRow("Status Akun", if (user.statusAktif) "Aktif" else "Non-Aktif")
            }
        }

        // A. Ubah Username
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Ubah Username", "Username saat ini: @${user.username}")
                OutlinedTextField(
                    value = newUsername,
                    onValueChange = { newUsername = it },
                    label = { Text("Username Baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_username_input")
                )
                Button(
                    onClick = { viewModel.updateUsername(newUsername) },
                    modifier = Modifier.fillMaxWidth().testTag("save_username_button")
                ) {
                    Text("Simpan Username")
                }
            }
        }

        // B. Ubah Email
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Ubah Email", "Memerlukan verifikasi password saat ini (re-authentication)")
                OutlinedTextField(
                    value = newEmail,
                    onValueChange = { newEmail = it },
                    label = { Text("Email Baru") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_email_input")
                )
                OutlinedTextField(
                    value = emailReauthPassword,
                    onValueChange = { emailReauthPassword = it },
                    label = { Text("Password Saat Ini (Autentikasi Ulang)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_email_reauth_input")
                )
                Button(
                    onClick = {
                        viewModel.updateEmail(newEmail, emailReauthPassword)
                        emailReauthPassword = ""
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_email_button")
                ) {
                    Text("Simpan & Verifikasi Email")
                }
            }
        }

        // C. Ubah Password
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Ubah Password", "Password baru minimal 6 karakter dan mengandung huruf & angka")
                OutlinedTextField(
                    value = oldPassword,
                    onValueChange = { oldPassword = it },
                    label = { Text("Password Lama") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_old_password_input")
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("Password Baru") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_new_password_input")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Konfirmasi Password Baru") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("settings_confirm_password_input")
                )
                Button(
                    onClick = {
                        viewModel.changePassword(oldPassword, newPassword, confirmPassword) {
                            oldPassword = ""
                            newPassword = ""
                            confirmPassword = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_password_button")
                ) {
                    Text("Simpan Perubahan Password")
                }
            }
        }

        InfoBannerCard(
            title = "Perlindungan Kredensial",
            body = "Password tidak pernah disimpan dalam bentuk teks biasa. Perubahan username, email, dan password tersimpan permanen."
        )

        OutlinedButton(
            onClick = { showLogoutConfirm = true },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_logout_button"),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ClusterLowColor)
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Keluar dari Akun")
        }
    }
}

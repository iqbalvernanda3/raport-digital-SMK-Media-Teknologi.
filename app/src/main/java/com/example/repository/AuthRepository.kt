package com.example.repository

import com.example.data.DatabaseSeeder
import com.example.data.RaportDao
import com.example.model.AktivitasEntity
import com.example.model.UserEntity
import com.example.model.UserRole
import com.example.utils.PasswordHasher
import com.example.utils.SessionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.util.UUID

class AuthRepository(
    private val dao: RaportDao,
    private val sessionManager: SessionManager
) {
    val currentUserIdFlow: Flow<String?> = sessionManager.currentUserIdFlow

    fun observeUser(uid: String): Flow<UserEntity?> = dao.observeUserById(uid)

    fun observeAllUsers(): Flow<List<UserEntity>> = dao.observeAllUsers()

    suspend fun ensureSeeded() {
        DatabaseSeeder.seedIfEmpty(dao)
    }

    suspend fun login(identifier: String, plainPassword: String): Result<UserEntity> {
        val cleanId = identifier.trim()
        if (cleanId.isEmpty() || plainPassword.isEmpty()) {
            return Result.failure(IllegalArgumentException("Username/email dan password wajib diisi."))
        }
        val user = dao.findUserByUsernameOrEmail(cleanId)
            ?: return Result.failure(IllegalArgumentException("Akun tidak ditemukan. Periksa username atau email Anda."))
        if (!user.statusAktif) {
            return Result.failure(IllegalStateException("Akun Anda berstatus non-aktif. Hubungi Administrator sekolah."))
        }
        if (!PasswordHasher.verifyPassword(plainPassword, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Password salah. Silakan coba kembali."))
        }
        sessionManager.saveSession(user.uid)
        dao.insertAktivitas(
            AktivitasEntity(
                logId = "log_${UUID.randomUUID()}",
                judul = "Login Pengguna",
                deskripsi = "${user.nama} masuk sebagai ${UserRole.fromString(user.role).displayName}.",
                olehNama = user.nama,
                olehRole = user.role
            )
        )
        return Result.success(user)
    }

    suspend fun verifyAccountForReset(identifier: String): Result<UserEntity> {
        val cleanId = identifier.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("Masukkan username atau email terdaftar."))
        }
        val user = dao.findUserByUsernameOrEmail(cleanId)
            ?: return Result.failure(IllegalArgumentException("Akun dengan username/email tersebut tidak ditemukan."))
        if (!user.statusAktif) {
            return Result.failure(IllegalStateException("Akun tidak aktif. Hubungi Administrator."))
        }
        return Result.success(user)
    }

    suspend fun resetPassword(uid: String, newPassword: String, confirmPassword: String): Result<Unit> {
        if (newPassword != confirmPassword) {
            return Result.failure(IllegalArgumentException("Konfirmasi password baru tidak cocok."))
        }
        PasswordHasher.isStrongPassword(newPassword)?.let { msg ->
            return Result.failure(IllegalArgumentException(msg))
        }
        val user = dao.getUserById(uid)
            ?: return Result.failure(IllegalStateException("Akun tidak ditemukan."))
        val updated = user.copy(passwordHash = PasswordHasher.hashPassword(newPassword))
        dao.upsertUser(updated)
        dao.insertAktivitas(
            AktivitasEntity(
                logId = "log_${UUID.randomUUID()}",
                judul = "Reset Password",
                deskripsi = "Password akun ${user.username} telah diatur ulang.",
                olehNama = user.nama,
                olehRole = user.role
            )
        )
        return Result.success(Unit)
    }

    suspend fun updateUsername(uid: String, newUsername: String): Result<UserEntity> {
        val clean = newUsername.trim().lowercase()
        if (clean.length < 4 || clean.contains(" ")) {
            return Result.failure(IllegalArgumentException("Username minimal 4 karakter dan tanpa spasi."))
        }
        val existing = dao.findUserByUsernameExcept(clean, uid)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("Username '$clean' sudah digunakan akun lain."))
        }
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("Pengguna tidak ditemukan."))
        val updated = user.copy(username = clean)
        dao.upsertUser(updated)
        dao.insertAktivitas(
            AktivitasEntity(
                logId = "log_${UUID.randomUUID()}",
                judul = "Pembaruan Username",
                deskripsi = "${user.nama} mengubah username menjadi @$clean.",
                olehNama = user.nama,
                olehRole = user.role
            )
        )
        return Result.success(updated)
    }

    suspend fun updateEmail(uid: String, newEmail: String, currentPasswordForReauth: String): Result<UserEntity> {
        val cleanEmail = newEmail.trim().lowercase()
        val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        if (!emailRegex.matches(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Format email tidak valid."))
        }
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("Pengguna tidak ditemukan."))
        if (!PasswordHasher.verifyPassword(currentPasswordForReauth, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Autentikasi ulang gagal. Password saat ini salah."))
        }
        val existing = dao.findUserByEmailExcept(cleanEmail, uid)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("Email '$cleanEmail' sudah terdaftar pada akun lain."))
        }
        val updated = user.copy(email = cleanEmail, emailTerverifikasi = true)
        dao.upsertUser(updated)
        dao.insertAktivitas(
            AktivitasEntity(
                logId = "log_${UUID.randomUUID()}",
                judul = "Pembaruan Email",
                deskripsi = "${user.nama} memperbarui email menjadi $cleanEmail.",
                olehNama = user.nama,
                olehRole = user.role
            )
        )
        return Result.success(updated)
    }

    suspend fun changePassword(
        uid: String,
        oldPassword: String,
        newPassword: String,
        confirmPassword: String
    ): Result<Unit> {
        val user = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("Pengguna tidak ditemukan."))
        if (!PasswordHasher.verifyPassword(oldPassword, user.passwordHash)) {
            return Result.failure(IllegalArgumentException("Password lama tidak sesuai (autentikasi ulang gagal)."))
        }
        if (newPassword != confirmPassword) {
            return Result.failure(IllegalArgumentException("Konfirmasi password baru tidak sama."))
        }
        if (oldPassword == newPassword) {
            return Result.failure(IllegalArgumentException("Password baru harus berbeda dari password lama."))
        }
        PasswordHasher.isStrongPassword(newPassword)?.let { msg ->
            return Result.failure(IllegalArgumentException(msg))
        }
        dao.upsertUser(user.copy(passwordHash = PasswordHasher.hashPassword(newPassword)))
        dao.insertAktivitas(
            AktivitasEntity(
                logId = "log_${UUID.randomUUID()}",
                judul = "Perubahan Password",
                deskripsi = "${user.nama} memperbarui kata sandi akun.",
                olehNama = user.nama,
                olehRole = user.role
            )
        )
        return Result.success(Unit)
    }

    suspend fun adminSaveUser(
        uid: String?,
        nama: String,
        username: String,
        email: String,
        role: UserRole,
        plainPassword: String?,
        statusAktif: Boolean,
        actorName: String
    ): Result<UserEntity> {
        val cleanNama = nama.trim()
        val cleanUsername = username.trim().lowercase()
        val cleanEmail = email.trim().lowercase()
        if (cleanNama.isEmpty()) return Result.failure(IllegalArgumentException("Nama lengkap wajib diisi."))
        if (cleanUsername.length < 4 || cleanUsername.contains(" ")) {
            return Result.failure(IllegalArgumentException("Username minimal 4 karakter tanpa spasi."))
        }
        val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        if (!emailRegex.matches(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Format email tidak valid."))
        }

        val targetUid = uid ?: "usr_${UUID.randomUUID().toString().take(8)}"
        if (dao.findUserByUsernameExcept(cleanUsername, targetUid) != null) {
            return Result.failure(IllegalArgumentException("Username sudah dipakai."))
        }
        if (dao.findUserByEmailExcept(cleanEmail, targetUid) != null) {
            return Result.failure(IllegalArgumentException("Email sudah terdaftar."))
        }

        val existing = if (uid != null) dao.getUserById(uid) else null
        val passwordHash = when {
            !plainPassword.isNullOrBlank() -> {
                PasswordHasher.isStrongPassword(plainPassword)?.let {
                    return Result.failure(IllegalArgumentException(it))
                }
                PasswordHasher.hashPassword(plainPassword)
            }
            existing != null -> existing.passwordHash
            else -> return Result.failure(IllegalArgumentException("Password wajib diisi untuk akun baru."))
        }

        val saved = UserEntity(
            uid = targetUid,
            nama = cleanNama,
            username = cleanUsername,
            email = cleanEmail,
            role = role.dbValue,
            passwordHash = passwordHash,
            statusAktif = statusAktif,
            emailTerverifikasi = true,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        dao.upsertUser(saved)
        dao.insertAktivitas(
            AktivitasEntity(
                logId = "log_${UUID.randomUUID()}",
                judul = if (existing == null) "Tambah Akun Pengguna" else "Ubah Akun Pengguna",
                deskripsi = "$actorName menyimpan akun ${saved.nama} (${role.displayName}).",
                olehNama = actorName,
                olehRole = UserRole.ADMIN.dbValue
            )
        )
        return Result.success(saved)
    }

    suspend fun adminDeleteUser(uid: String, actorUid: String, actorName: String): Result<Unit> {
        if (uid == actorUid) {
            return Result.failure(IllegalStateException("Tidak dapat menghapus akun yang sedang aktif digunakan."))
        }
        val target = dao.getUserById(uid) ?: return Result.failure(IllegalStateException("Akun tidak ditemukan."))
        dao.deleteUserById(uid)
        dao.insertAktivitas(
            AktivitasEntity(
                logId = "log_${UUID.randomUUID()}",
                judul = "Hapus Akun Pengguna",
                deskripsi = "$actorName menghapus akun ${target.nama} (@${target.username}).",
                olehNama = actorName,
                olehRole = UserRole.ADMIN.dbValue
            )
        )
        return Result.success(Unit)
    }

    suspend fun getCurrentUserSnapshot(): UserEntity? {
        val uid = sessionManager.currentUserIdFlow.firstOrNull() ?: return null
        return dao.getUserById(uid)
    }

    suspend fun logout() {
        sessionManager.clearSession()
    }
}

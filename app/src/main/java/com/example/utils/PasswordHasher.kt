package com.example.utils

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object PasswordHasher {
    private const val SALT_BYTES = 16

    fun hashPassword(plainPassword: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val saltEncoded = Base64.getEncoder().encodeToString(salt)
        val digest = sha256(salt + plainPassword.toByteArray(Charsets.UTF_8))
        return "$saltEncoded:$digest"
    }

    fun verifyPassword(plainPassword: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        if (parts.size != 2) return false
        val salt = try {
            Base64.getDecoder().decode(parts[0])
        } catch (_: IllegalArgumentException) {
            return false
        }
        val computed = sha256(salt + plainPassword.toByteArray(Charsets.UTF_8))
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            parts[1].toByteArray(Charsets.UTF_8)
        )
    }

    fun isStrongPassword(password: String): String? {
        if (password.length < 6) return "Password minimal 6 karakter."
        if (!password.any { it.isDigit() }) return "Password harus mengandung minimal 1 angka."
        if (!password.any { it.isLetter() }) return "Password harus mengandung minimal 1 huruf."
        return null
    }

    private fun sha256(input: ByteArray): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(input)
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

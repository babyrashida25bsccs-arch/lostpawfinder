package com.lostpawfinder.app.util

import java.security.MessageDigest
import java.security.SecureRandom

object PasswordHasher {
    private const val ITERATIONS = 2000

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hash(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var current = "$salt:$password".toByteArray(Charsets.UTF_8)
        repeat(ITERATIONS) {
            digest.reset()
            current = digest.digest(current)
        }
        return "$salt:${current.joinToString("") { "%02x".format(it) }}"
    }

    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split(":", limit = 2)
        if (parts.size != 2) return false
        val expected = hash(password, parts[0])
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            stored.toByteArray(Charsets.UTF_8)
        )
    }
}

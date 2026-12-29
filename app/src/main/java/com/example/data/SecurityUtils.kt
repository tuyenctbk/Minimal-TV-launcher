package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

object SecurityUtils {
    private val secureRandom = SecureRandom()

    fun hashAnswer(answer: String): String {
        val normalized = answer.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty()) return ""
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        val digest = sha256(salt, normalized.toByteArray(Charsets.UTF_8))
        return "${salt.toHexString()}:${digest.toHexString()}"
    }

    fun verifyAnswer(enteredAnswer: String, storedHash: String): Boolean {
        val normalized = enteredAnswer.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty() || storedHash.isBlank()) return false
        val parts = storedHash.split(":")
        if (parts.size != 2) return false
        val salt = parts[0].fromHexString() ?: return false
        val expectedHash = parts[1].fromHexString() ?: return false
        val actualHash = sha256(salt, normalized.toByteArray(Charsets.UTF_8))
        return MessageDigest.isEqual(actualHash, expectedHash)
    }

    private fun sha256(salt: ByteArray, input: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        md.update(input)
        return md.digest()
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { byte -> "%02x".format(Locale.US, byte) }

    private fun String.fromHexString(): ByteArray? {
        if (length % 2 != 0) return null
        return try {
            ByteArray(length / 2) { index ->
                substring(index * 2, index * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }
}

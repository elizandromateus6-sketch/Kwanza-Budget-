package com.example.domain.service

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Local PIN hashing helper.
 * IMPORTANT: PIN protection is an app access lock ONLY — it does NOT encrypt the underlying SQLite database.
 * Architecture allows swapping this out for Android Keystore + SQLCipher in a future phase.
 */
object PinSecurityService {
    private const val SALT_BYTES = 16

    fun generateSalt(): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        return bytesToHex(salt)
    }

    fun hashPin(pin: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$saltHex:$pin".toByteArray(Charsets.UTF_8)
        // Multiple rounds for basic local brute-force slowdown
        var hash = digest.digest(input)
        repeat(1000) {
            digest.reset()
            hash = digest.digest(hash + saltHex.toByteArray(Charsets.UTF_8))
        }
        return bytesToHex(hash)
    }

    fun verifyPin(pin: String, expectedHash: String, saltHex: String): Boolean {
        val computed = hashPin(pin, saltHex)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8),
        )
    }

    private fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }
}

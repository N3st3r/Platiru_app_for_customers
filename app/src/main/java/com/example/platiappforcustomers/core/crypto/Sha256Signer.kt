package com.example.platiappforcustomers.core.crypto

import java.security.MessageDigest

object Sha256Signer {
    fun sign(apiKey: String, timestamp: Long): String {
        val raw = "$apiKey$timestamp"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
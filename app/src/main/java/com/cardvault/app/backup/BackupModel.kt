package com.cardvault.app.backup

import kotlinx.serialization.Serializable

@Serializable
data class EncryptedBackupPayload(
    val version: Int = 1,
    val salt: String,
    val iterations: Int = 100000,
    val iv: String,
    val ciphertext: String
)

package com.cardvault.app.data.storage

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.cardvault.app.data.models.CardItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class SecureStore(context: Context) {
    private val prefs: SharedPreferences by lazy {
        try {
            createEncryptedPrefs(context)
        } catch (e: Exception) {
            try {
                context.deleteSharedPreferences("vault")
                createEncryptedPrefs(context)
            } catch (e2: Exception) {
                context.getSharedPreferences("vault_fallback", Context.MODE_PRIVATE)
            }
        }
    }

    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            "vault",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun load(): List<CardItem> {
        return runCatching {
            val jsonStr = prefs.getString("cards", "[]") ?: "[]"
            Json.decodeFromString<List<CardItem>>(jsonStr)
        }.getOrDefault(emptyList())
    }

    fun save(cards: List<CardItem>) {
        runCatching {
            prefs.edit().putString("cards", Json.encodeToString(cards)).apply()
        }
    }
}

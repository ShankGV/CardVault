package com.cardvault.app.backup

import android.content.Context
import android.net.Uri
import com.cardvault.app.data.models.CardItem
import com.cardvault.app.validation.CardValidator
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object BackupManager {

    private val json = Json { ignoreUnknownKeys = true }

    fun exportBackup(
        context: Context,
        uri: Uri,
        cards: List<CardItem>,
        password: CharArray
    ): Boolean {
        return try {
            val jsonText = json.encodeToString(cards)
            val encryptedPayload = BackupCrypto.encrypt(jsonText, password)
            val outputJson = json.encodeToString(encryptedPayload)

            context.contentResolver.openOutputStream(uri)?.use { os ->
                os.write(outputJson.toByteArray(Charsets.UTF_8))
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    data class BackupParseResult(
        val importedCards: List<CardItem>,
        val duplicateCount: Int
    )

    fun readAndDecryptBackup(
        context: Context,
        uri: Uri,
        password: CharArray,
        existingCards: List<CardItem>
    ): BackupParseResult? {
        return try {
            val outputJson = context.contentResolver.openInputStream(uri)?.use { isStream ->
                isStream.bufferedReader().readText()
            } ?: return null

            val payload = json.decodeFromString<EncryptedBackupPayload>(outputJson)
            val decryptedJson = BackupCrypto.decrypt(payload, password)
            val importedCards = json.decodeFromString<List<CardItem>>(decryptedJson)

            val existingNormalizedNumbers = existingCards
                .map { CardValidator.normalizeCardNumber(it.number) }
                .filter { it.isNotEmpty() }
                .toSet()

            var duplicateCount = 0
            for (card in importedCards) {
                val norm = CardValidator.normalizeCardNumber(card.number)
                if (norm.isNotEmpty() && existingNormalizedNumbers.contains(norm)) {
                    duplicateCount++
                }
            }

            BackupParseResult(importedCards = importedCards, duplicateCount = duplicateCount)
        } catch (e: Exception) {
            null
        }
    }

    fun mergeCards(existingCards: List<CardItem>, importedCards: List<CardItem>): List<CardItem> {
        val existingNormalizedNumbers = existingCards
            .map { CardValidator.normalizeCardNumber(it.number) }
            .filter { it.isNotEmpty() }
            .toMutableSet()

        val result = existingCards.toMutableList()

        for (card in importedCards) {
            val norm = CardValidator.normalizeCardNumber(card.number)
            if (norm.isEmpty() || !existingNormalizedNumbers.contains(norm)) {
                result.add(card)
                if (norm.isNotEmpty()) existingNormalizedNumbers.add(norm)
            }
        }

        return result
    }
}

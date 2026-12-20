package com.cardvault.app.validation

import com.cardvault.app.data.models.CardItem

object DuplicateCardDetector {
    fun findDuplicate(
        existingCards: List<CardItem>,
        rawNumber: String,
        currentCardId: String? = null
    ): CardItem? {
        val normalizedInput = CardValidator.normalizeCardNumber(rawNumber)
        if (normalizedInput.isEmpty()) return null

        return existingCards.firstOrNull { card ->
            if (currentCardId != null && card.id == currentCardId) {
                false
            } else {
                val normalizedExisting = CardValidator.normalizeCardNumber(card.number)
                normalizedExisting.isNotEmpty() && normalizedExisting == normalizedInput
            }
        }
    }
}

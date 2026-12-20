package com.cardvault.app.data.models

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CardItem(
    val id: String = UUID.randomUUID().toString(),
    val nickname: String,
    val number: String,
    val holder: String,
    val expiry: String,
    val cvv: String,
    val statementDay: String,
    val network: String = "",
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

fun formatCardForSharing(card: CardItem): String {
    val lines = mutableListOf<String>()

    val nickname = card.nickname.trim()
    if (nickname.isNotBlank()) {
        lines.add(nickname)
        lines.add("")
    }

    val number = card.number.trim()
    if (number.isNotBlank()) {
        lines.add("Card Number: $number")
    }

    val holder = card.holder.trim()
    if (holder.isNotBlank() && !isPlaceholderValue(holder)) {
        lines.add("Cardholder: $holder")
    }

    val expiry = card.expiry.trim()
    if (expiry.isNotBlank() && !isPlaceholderValue(expiry)) {
        lines.add("Expiry: $expiry")
    }

    val cvv = card.cvv.trim()
    if (cvv.isNotBlank() && !isPlaceholderValue(cvv)) {
        lines.add("CVV: $cvv")
    }

    val network = card.network.trim()
    if (network.isNotBlank() && !isPlaceholderValue(network)) {
        lines.add("Network: $network")
    }

    val statementDay = card.statementDay.trim()
    if (statementDay.isNotBlank() && !isPlaceholderValue(statementDay)) {
        lines.add("Statement Date: $statementDay")
    }

    return lines.joinToString("\n").trimEnd()
}

private fun isPlaceholderValue(value: String): Boolean {
    val lower = value.trim().lowercase()
    return lower == "n/a" || lower == "na" || lower == "not set" || lower == "none" || lower == "null"
}

fun formatCardsForSharing(cards: List<CardItem>): String {
    return cards.joinToString("\n\n----------------\n\n") { formatCardForSharing(it) }
}

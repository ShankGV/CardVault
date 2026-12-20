package com.cardvault.app.import

data class ParsedCardDetails(
    val nickname: String? = null,
    val number: String? = null,
    val holder: String? = null,
    val expiry: String? = null,
    val cvv: String? = null,
    val statementDay: String? = null,
    val network: String? = null,
    val isLuhnValid: Boolean? = null
)

package com.cardvault.app.validation

import java.util.Calendar

object CardValidator {

    data class ValidationResult(
        val isValid: Boolean,
        val warningMessage: String? = null
    )

    fun normalizeCardNumber(rawNumber: String): String {
        return rawNumber.filter { it.isDigit() }
    }

    fun isValidLuhn(number: String): Boolean {
        val digits = normalizeCardNumber(number)
        if (digits.length < 12) return false

        var sum = 0
        var isSecond = false
        for (i in digits.length - 1 downTo 0) {
            var d = digits[i] - '0'
            if (isSecond) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
            isSecond = !isSecond
        }
        return sum % 10 == 0
    }

    fun detectNetwork(rawNumber: String): String {
        val digits = normalizeCardNumber(rawNumber)
        if (digits.isEmpty()) return ""

        return when {
            digits.startsWith("4") -> "Visa"
            digits.matches(Regex("^(5[1-5]|222[1-9]|22[3-9][0-9]|2[3-6][0-9]{2}|27[0-1][0-9]|2720).*")) -> "Mastercard"
            digits.startsWith("34") || digits.startsWith("37") -> "Amex"
            digits.startsWith("60") || digits.startsWith("65") || digits.startsWith("81") ||
                    digits.startsWith("82") || digits.startsWith("508") || digits.startsWith("353") ||
                    digits.startsWith("356") -> "RuPay"
            digits.startsWith("6011") || digits.startsWith("65") ||
                    digits.matches(Regex("^64[4-9].*")) -> "Discover"
            digits.matches(Regex("^35(2[89]|[3-8][0-9]).*")) -> "JCB"
            digits.matches(Regex("^(30[0-5]|36|38).*")) -> "Diners Club"
            else -> ""
        }
    }

    fun validateCardNumber(rawNumber: String): ValidationResult {
        val digits = normalizeCardNumber(rawNumber)
        if (digits.isEmpty()) {
            return ValidationResult(isValid = false, warningMessage = "Card number is required")
        }
        if (digits.length < 12 || digits.length > 19) {
            return ValidationResult(isValid = false, warningMessage = "Card number length should be 12 to 19 digits")
        }
        if (!isValidLuhn(digits)) {
            return ValidationResult(isValid = true, warningMessage = "Card number may be invalid")
        }
        return ValidationResult(isValid = true)
    }

    fun validateExpiry(rawExpiry: String): ValidationResult {
        val trimmed = rawExpiry.trim()
        if (trimmed.isEmpty()) return ValidationResult(isValid = true)

        val parts = trimmed.split("/", "-")
        if (parts.size != 2) {
            return ValidationResult(isValid = true, warningMessage = "Use MM/YY or MM/YYYY format")
        }

        val month = parts[0].trim().toIntOrNull()
        val year = parts[1].trim().toIntOrNull()

        if (month == null || month !in 1..12) {
            return ValidationResult(isValid = true, warningMessage = "Expiry month must be between 01 and 12")
        }

        if (year == null) {
            return ValidationResult(isValid = true, warningMessage = "Expiry year is invalid")
        }

        val fullYear = if (year < 100) 2000 + year else year
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val currentMonth = Calendar.getInstance().get(Calendar.MONTH) + 1

        if (fullYear < currentYear || (fullYear == currentYear && month < currentMonth)) {
            return ValidationResult(isValid = true, warningMessage = "Card appears to be expired")
        }

        return ValidationResult(isValid = true)
    }

    fun validateCvv(rawCvv: String): ValidationResult {
        val digits = rawCvv.filter { it.isDigit() }
        if (rawCvv.isNotBlank() && (digits.length < 3 || digits.length > 4)) {
            return ValidationResult(isValid = true, warningMessage = "CVV is usually 3 or 4 digits")
        }
        return ValidationResult(isValid = true)
    }
}

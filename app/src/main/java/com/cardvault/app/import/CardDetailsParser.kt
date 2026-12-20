package com.cardvault.app.import

object CardDetailsParser {

    fun parse(text: String): ParsedCardDetails {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }

        var nickname: String? = null
        var number: String? = null
        var holder: String? = null
        var expiry: String? = null
        var cvv: String? = null
        var statementDay: String? = null
        var network: String? = null
        var isLuhnValid: Boolean? = null

        // 1. Card Number & Luhn
        val numberRegex = Regex("""(?:\d{4}[\s\-]?){3,4}\d{1,4}|\d{12,19}""")
        val numberMatch = numberRegex.find(text)
        if (numberMatch != null) {
            val rawDigits = numberMatch.value.filter { it.isDigit() }
            if (rawDigits.length in 12..19) {
                number = rawDigits
                isLuhnValid = checkLuhn(rawDigits)
            }
        }

        // 2. Expiry Date (MM/YY or MM/YYYY)
        val expiryRegex = Regex("""(?i)(?:VALID\s+THRU|EXPIRES|EXPIRY|EXP|GOOD\s+THRU)?\s*[:\.\-]?\s*\b(0[1-9]|1[0-2])\s*[\/\-]\s*(20\d{2}|\d{2})\b""")
        val expiryMatch = expiryRegex.find(text)
        if (expiryMatch != null) {
            val month = expiryMatch.groupValues[1]
            var year = expiryMatch.groupValues[2]
            if (year.length == 4) {
                year = year.takeLast(2)
            }
            expiry = "$month/$year"
        }

        // 3. Network Detection (Explicit or Inferred)
        val networks = listOf(
            "Visa", "Mastercard", "American Express", "Amex",
            "RuPay", "Discover", "Diners Club", "Diners", "JCB", "UnionPay"
        )
        for (net in networks) {
            if (text.contains(net, ignoreCase = true)) {
                network = when (net.lowercase()) {
                    "amex" -> "American Express"
                    "diners" -> "Diners Club"
                    "mastercard" -> "Mastercard"
                    "rupay" -> "RuPay"
                    "visa" -> "Visa"
                    "discover" -> "Discover"
                    "jcb" -> "JCB"
                    "unionpay" -> "UnionPay"
                    else -> net
                }
                break
            }
        }
        if (network == null && number != null) {
            network = inferNetworkFromNumber(number)
        }

        // 4. CVV / CVC
        val cvvExplicitRegex = Regex("""(?i)\b(?:CVV2?|CVC2?|CID|SECURITY\s*CODE|CARD\s*CODE|CVV|CVC)\b\s*[:\.\-]?\s*([0-9]{3,4})\b""")
        val cvvMatch = cvvExplicitRegex.find(text)
        if (cvvMatch != null) {
            cvv = cvvMatch.groupValues[1]
        } else {
            // Check standalone 3-4 digit lines that are not part of expiry or card number
            for (line in lines) {
                if (line.matches(Regex("""^\d{3,4}$"""))) {
                    if (expiry != null && line in expiry) continue
                    if (number != null && number.contains(line)) continue
                    cvv = line
                    break
                }
            }
        }

        // 5. Statement Date
        val statementRegex = Regex("""(?i)(?:STATEMENT\s*(?:DATE|DAY)?|BILLING\s*DATE)\s*[:\.\-]?\s*(\d{1,2}(?:st|nd|rd|th)?(?:\s+of\s+every\s+month)?)\b""")
        val statementMatch = statementRegex.find(text)
        if (statementMatch != null) {
            statementDay = statementMatch.groupValues[1]
        } else {
            for (line in lines) {
                if (line.contains("statement", ignoreCase = true)) {
                    val dayMatch = Regex("""\b(\d{1,2}(?:st|nd|rd|th)?)\b""", RegexOption.IGNORE_CASE).find(line)
                    if (dayMatch != null) {
                        statementDay = dayMatch.groupValues[1]
                        break
                    }
                }
            }
        }

        // 6. Cardholder Name
        val holderRegex = Regex("""(?i)(?:CARDHOLDER|HOLDER|NAME|MEMBER\s+NAME)\s*[:\.\-]?\s*([A-Za-z\s\.\-]{2,30})""")
        val holderMatch = holderRegex.find(text)
        if (holderMatch != null) {
            val candidate = holderMatch.groupValues[1].trim()
            if (isLikelyName(candidate)) {
                holder = candidate
            }
        }
        if (holder == null) {
            for (line in lines) {
                if (isExcludedLine(line)) continue
                if (line.matches(Regex("""^[A-Za-z\s\.\-]{2,30}$"""))) {
                    val upper = line.uppercase()
                    if (upper != "VISA" && upper != "MASTERCARD" && upper != "AMEX" && upper != "RUPAY") {
                        holder = line.trim()
                        break
                    }
                }
            }
        }

        // 7. Card Nickname
        for (line in lines) {
            if (isExcludedLine(line)) continue
            if (holder != null && line.equals(holder, ignoreCase = true)) continue
            if (number != null && line.filter { it.isDigit() }.length >= 10) continue
            if (network != null && line.contains(network, ignoreCase = true)) continue
            if (line.matches(Regex("""(?i)^[A-Za-z0-9\s]{3,30}$"""))) {
                nickname = line.trim()
                break
            }
        }

        return ParsedCardDetails(
            nickname = nickname,
            number = number,
            holder = holder,
            expiry = expiry,
            cvv = cvv,
            statementDay = statementDay,
            network = network,
            isLuhnValid = isLuhnValid
        )
    }

    fun checkLuhn(number: String): Boolean {
        val digits = number.filter { it.isDigit() }
        if (digits.length < 12 || digits.length > 19) return false
        var sum = 0
        var alternate = false
        for (i in digits.length - 1 downTo 0) {
            var n = digits[i] - '0'
            if (alternate) {
                n *= 2
                if (n > 9) n -= 9
            }
            sum += n
            alternate = !alternate
        }
        return sum % 10 == 0
    }

    private fun inferNetworkFromNumber(number: String): String? {
        val clean = number.filter { it.isDigit() }
        return when {
            clean.startsWith("4") -> "Visa"
            clean.matches(Regex("""^(?:5[1-5]|222[1-9]|22[3-9]\d|2[3-6]\d{2}|27[0-1]\d|2720).*""")) -> "Mastercard"
            clean.startsWith("34") || clean.startsWith("37") -> "American Express"
            clean.startsWith("60") || clean.startsWith("65") || clean.startsWith("81") || clean.startsWith("82") || clean.startsWith("508") || clean.startsWith("353") || clean.startsWith("356") -> "RuPay"
            clean.matches(Regex("""^(?:30[0-5]|36|38).*""")) -> "Diners Club"
            clean.matches(Regex("""^(?:352[89]|35[3-8]\d).*""")) -> "JCB"
            clean.startsWith("62") -> "UnionPay"
            else -> null
        }
    }

    private fun isExcludedLine(line: String): Boolean {
        val upper = line.uppercase()
        val excludedKeywords = listOf(
            "CARD NUMBER", "VALID THRU", "EXPIRES", "EXPIRY", "CVV", "CVC",
            "STATEMENT", "VISA", "MASTERCARD", "AMEX", "RUPAY", "DISCOVER",
            "DINERS", "JCB", "CARDVAULT", "SECURITY CODE"
        )
        return excludedKeywords.any { upper.contains(it) } || line.filter { it.isDigit() }.length >= 10
    }

    private fun isLikelyName(str: String): Boolean {
        val upper = str.uppercase()
        if (upper.contains("VISA") || upper.contains("CARD") || upper.contains("THRU") || upper.contains("STATEMENT")) return false
        return str.length in 2..35
    }
}

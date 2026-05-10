package com.example.myapplication.data

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import kotlin.random.Random

@Immutable
data class PasswordGeneratorConfig(
    val length: Int = 16,
    val includeUppercase: Boolean = true,
    val includeLowercase: Boolean = true,
    val includeDigits: Boolean = true,
    val includeSpecial: Boolean = true
)

enum class PasswordStrength(val label: String, val colorHex: Long, val score: Int) {
    WEAK("弱", 0xFFFF4B4B, 1),
    FAIR("一般", 0xFFFF9800, 2),
    GOOD("良好", 0xFFFFC107, 3),
    STRONG("强", 0xFF8BC34A, 4),
    VERY_STRONG("非常强", 0xFF4CAF50, 5)
}

object PasswordGenerator {

    private const val UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val LOWERCASE = "abcdefghijklmnopqrstuvwxyz"
    private const val DIGITS = "0123456789"
    private const val SPECIAL = "!@#\$%^&*()_+-=[]{}|;:,.<>?"

    private val commonWeakPasswords = setOf(
        "123456", "password", "12345678", "qwerty", "123456789",
        "12345", "1234", "111111", "1234567", "abc123",
        "password1", "admin", "1234567890", "654321", "000000",
        "letmein", "welcome", "monkey", "dragon", "master",
        "login", "passw0rd", "hello", "shadow", "sunshine",
        "princess", "football", "iloveyou", "trustno1", "abc12345",
        "qazwsx", "password123", "123123", "admin123", "root",
        "changeme", "fuckyou", "fuck", "shit", "asshole",
        "p@ssw0rd", "p@ssword", "passw0rd!", "Password1", "Password123"
    )

    private val commonWeakPasswordsLower = commonWeakPasswords.map { it }.toSet()

    private val sequentialPatterns = listOf(
        "012", "123", "234", "345", "456", "567", "678", "789",
        "987", "876", "765", "654", "543", "432", "321", "210",
        "abc", "bcd", "cde", "def", "efg", "fgh", "ghi", "hij",
        "ijk", "jkl", "klm", "lmn", "mno", "nop", "opq", "pqr",
        "qrs", "rst", "stu", "tuv", "uvw", "vwx", "wxy", "xyz",
        "zyx", "yxw", "xwv", "wvu", "vut", "uts", "tsr", "srq",
        "rqp", "qpo", "pon", "onm", "nml", "mlk", "lkj", "kji",
        "jih", "ihg", "hgf", "gfe", "fed", "edc", "dcb", "cba",
        "qwe", "wer", "ert", "rty", "tyu", "yui", "uio", "iop",
        "asd", "sdf", "dfg", "fgh", "ghj", "hjk", "jkl",
        "zxc", "xcv", "cvb", "vbn", "bnm",
        "!!", "??", "..", ",,", "--", "==", "++", "**"
    )

    private val sequentialPatternSet = sequentialPatterns.toSet()
    private val sequentialPatternReversedSet = sequentialPatterns.map { it.reversed() }.toSet()

    fun generate(config: PasswordGeneratorConfig): String {
        val charPool = buildString {
            if (config.includeUppercase) append(UPPERCASE)
            if (config.includeLowercase) append(LOWERCASE)
            if (config.includeDigits) append(DIGITS)
            if (config.includeSpecial) append(SPECIAL)
        }

        if (charPool.isEmpty()) return ""

        val required = buildList {
            if (config.includeUppercase) add(UPPERCASE.random())
            if (config.includeLowercase) add(LOWERCASE.random())
            if (config.includeDigits) add(DIGITS.random())
            if (config.includeSpecial) add(SPECIAL.random())
        }

        val remaining = config.length - required.size
        val randomChars = (1..remaining.coerceAtLeast(0)).map { charPool.random() }

        val allChars = (required + randomChars).toMutableList()
        allChars.shuffle()

        return allChars.joinToString("")
    }

    fun evaluateStrength(password: String): PasswordStrength {
        if (password.isEmpty()) return PasswordStrength.WEAK

        val lower = password.lowercase()

        if (lower in commonWeakPasswordsLower) return PasswordStrength.WEAK

        if (lower.length >= 4) {
            val containsSequential = sequentialPatternSet.any { pattern ->
                lower.contains(pattern)
            }
            val containsReversedSequential = sequentialPatternReversedSet.any { pattern ->
                lower.contains(pattern)
            }
            if (containsSequential || containsReversedSequential) {
                return PasswordStrength.WEAK
            }
        }

        val charCount = password.groupBy { it }.mapValues { it.value.size }
        val maxRepeat = charCount.values.maxOrNull() ?: 1
        if (maxRepeat >= password.length / 2 && password.length >= 4) return PasswordStrength.WEAK

        val hasUpper = password.any { it.isUpperCase() }
        val hasLower = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecial = password.any { it in SPECIAL }
        val varietyScore = listOf(hasUpper, hasLower, hasDigit, hasSpecial).count { it }

        var score = 0

        if (password.length < 6) return PasswordStrength.WEAK
        if (password.length >= 8) score++
        if (password.length >= 12) score++
        if (password.length >= 16) score++

        score += varietyScore

        if (score <= 2) return PasswordStrength.WEAK
        if (score <= 3) return PasswordStrength.FAIR
        if (score <= 4) return PasswordStrength.GOOD
        if (score <= 5) return PasswordStrength.STRONG
        return PasswordStrength.VERY_STRONG
    }
}

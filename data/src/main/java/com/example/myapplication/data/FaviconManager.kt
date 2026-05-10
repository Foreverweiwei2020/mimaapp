package com.example.myapplication.data

import java.net.URL

object FaviconManager {

    private const val GOOGLE_FAVICON_BASE = "https://www.google.com/s2/favicons"

    fun getFaviconUrl(subtitle: String, size: Int = 64): String {
        val domain = extractDomain(subtitle) ?: return ""
        if (domain.isBlank()) return ""
        return "$GOOGLE_FAVICON_BASE?domain=$domain&sz=$size"
    }

    private fun extractDomain(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        return try {
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                val url = URL(trimmed)
                url.host
            } else if (trimmed.contains(".") && !trimmed.contains(" ") && trimmed.count { it == '.' } <= 3) {
                if (trimmed.contains("@")) {
                    trimmed.substringAfter("@").substringBefore(":").substringBefore("/")
                } else {
                    trimmed.substringBefore("/").substringBefore(":")
                }
            } else {
                null
            }
        } catch (e: Exception) {
            AppLogger.e("FaviconManager: failed to extract domain from '$trimmed'", e)
            null
        }
    }
}

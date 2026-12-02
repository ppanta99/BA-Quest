package com.example.ui.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI
import java.util.Locale

/**
 * Validates and opens BA Quest's verified publicly hosted Privacy Policy URL.
 * Rejects blank, non-HTTPS, and placeholder URLs so unverified or broken links are never exposed.
 */
object PrivacyPolicyHelper {

    private val disallowedHosts = setOf(
        "example.com",
        "www.example.com",
        "example.org",
        "www.example.org",
        "example.net",
        "www.example.net",
        "localhost",
        "127.0.0.1",
        "0.0.0.0",
        "your-domain.com",
        "yourdomain.com",
        "placeholder.com"
    )

    private val placeholderTokens = listOf(
        "todo",
        "changeme",
        "replace-me",
        "replace_me",
        "your_domain",
        "your-domain"
    )

    fun resolveVerifiedUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.any { it.isWhitespace() }) return null

        val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "https") return null
        if (!parsed.userInfo.isNullOrEmpty()) return null

        val host = parsed.host?.lowercase(Locale.ROOT)?.trimEnd('.') ?: return null
        if (host.isEmpty() || !host.contains('.')) return null
        if (host in disallowedHosts) return null
        if (placeholderTokens.any { token -> trimmed.lowercase(Locale.ROOT).contains(token) }) return null

        return trimmed
    }

    fun buildSecureBrowserIntent(verifiedUrl: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(verifiedUrl)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun openVerifiedPrivacyPolicy(context: Context, rawUrl: String?): Boolean {
        val verifiedUrl = resolveVerifiedUrl(rawUrl) ?: return false
        val intent = buildSecureBrowserIntent(verifiedUrl)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}

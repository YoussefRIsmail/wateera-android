package com.wateera.app.core.security

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.net.URI

/**
 * Centralized external URL & Intent validator.
 * Strictly permits HTTPS URLs to prevent javascript:, file://, or unexpected scheme launches.
 */
object SafeIntentHelper {

    fun isSafeHttpsUrl(rawUrl: String?): Boolean {
        val candidate = rawUrl?.trim().orEmpty()
        if (candidate.isBlank()) return false
        return runCatching {
            val uri = URI(candidate)
            uri.scheme?.equals("https", ignoreCase = true) == true &&
                !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    /**
     * Launches [rawUrl] in an external browser ONLY if it passes strict HTTPS validation.
     * Returns `true` if launched safely, `false` if rejected or no handler exists.
     */
    fun openHttpsUrl(context: Context, rawUrl: String?): Boolean {
        if (!isSafeHttpsUrl(rawUrl)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl!!.trim())).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

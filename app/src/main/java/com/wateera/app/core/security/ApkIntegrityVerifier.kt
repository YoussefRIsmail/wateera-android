package com.wateera.app.core.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.wateera.app.BuildConfig
import java.security.MessageDigest

data class ApkIntegrityStatus(
    val isVerifiedOfficial: Boolean,
    val isDebugBuild: Boolean,
    val actualSha256: String
)

/**
 * Offline APK signing-certificate SHA-256 verifier for GitHub Releases distribution.
 * Requires zero Google Play Services or backend server calls.
 * Non-blocking: exposes a verification badge in Studio -> Security.
 */
object ApkIntegrityVerifier {
    const val OFFICIAL_RELEASE_CERT_SHA256 =
        "DB:6F:6C:C2:31:B5:D5:6A:A6:A8:FC:69:81:02:7C:A5:12:8F:5F:8A:53:56:ED:E4:14:D9:45:D9:DA:15:C7:A7"

    fun formatSha256(bytes: ByteArray): String =
        bytes.joinToString(":") { "%02X".format(it) }

    fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(
            a.trim().uppercase().toByteArray(Charsets.UTF_8),
            b.trim().uppercase().toByteArray(Charsets.UTF_8)
        )

    @Suppress("DEPRECATION")
    fun verify(context: Context): ApkIntegrityStatus {
        val isDebug = BuildConfig.DEBUG
        val actual = runCatching {
            val pm = context.packageManager
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null) "" else {
                val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
                formatSha256(digest)
            }
        }.getOrDefault("")

        val matches = actual.isNotBlank() && constantTimeEquals(actual, OFFICIAL_RELEASE_CERT_SHA256)
        return ApkIntegrityStatus(
            isVerifiedOfficial = matches,
            isDebugBuild = isDebug,
            actualSha256 = actual
        )
    }
}

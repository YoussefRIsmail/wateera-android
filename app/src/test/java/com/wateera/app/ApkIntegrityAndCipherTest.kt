package com.wateera.app

import com.wateera.app.core.security.ApkIntegrityVerifier
import com.wateera.app.core.security.SensitiveFieldCipher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkIntegrityAndCipherTest {

    @Test
    fun formatSha256_formatsColonSeparatedUppercaseHex() {
        val bytes = byteArrayOf(0x0A, 0x1B, 0xFF.toByte(), 0x00)
        assertEquals("0A:1B:FF:00", ApkIntegrityVerifier.formatSha256(bytes))
    }

    @Test
    fun constantTimeEquals_matchesCaseInsensitively() {
        val official = ApkIntegrityVerifier.OFFICIAL_RELEASE_CERT_SHA256
        assertTrue(ApkIntegrityVerifier.constantTimeEquals(official, official.lowercase()))
        assertFalse(ApkIntegrityVerifier.constantTimeEquals(official, official.replace("DB", "00")))
    }

    @Test
    fun sensitiveFieldCipher_detectsPrefixAccurately() {
        assertTrue(SensitiveFieldCipher.isEncrypted("enc:v1:abc123"))
        assertFalse(SensitiveFieldCipher.isEncrypted("legacy plaintext note"))
        assertFalse(SensitiveFieldCipher.isEncrypted(""))
    }
}

package com.wateera.app.core.security

import android.content.Context
import android.util.Base64
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hardware-backed Google Tink AES-256-GCM field-level cipher for sensitive local data
 * (private Notes & Muhasabah reflections). Zero extra native APK bloat.
 * Backward-compatible: transparently passes through legacy plaintext values without a prefix.
 */
@Singleton
class SensitiveFieldCipher @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val aead: Aead by lazy {
        AeadConfig.register()
        AndroidKeysetManager.Builder()
            .withSharedPref(context, KEYSET_NAME, PREF_FILE)
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()
            .keysetHandle
            .getPrimitive(Aead::class.java)
    }

    fun encrypt(plainText: String, aad: String = DEFAULT_AAD): String {
        if (plainText.isBlank() || plainText.startsWith(PREFIX)) return plainText
        return runCatching {
            val ct = aead.encrypt(plainText.toByteArray(Charsets.UTF_8), aad.toByteArray(Charsets.UTF_8))
            PREFIX + Base64.encodeToString(ct, Base64.NO_WRAP)
        }.getOrDefault(plainText)
    }

    fun decrypt(storedValue: String, aad: String = DEFAULT_AAD): String {
        if (!isEncrypted(storedValue)) return storedValue
        return runCatching {
            val payload = storedValue.removePrefix(PREFIX)
            val pt = aead.decrypt(Base64.decode(payload, Base64.NO_WRAP), aad.toByteArray(Charsets.UTF_8))
            pt.toString(Charsets.UTF_8)
        }.getOrDefault("")
    }

    companion object {
        const val PREFIX = "enc:v1:"
        private const val KEYSET_NAME = "wateera_field_keyset"
        private const val PREF_FILE = "wateera_field_crypto_prefs"
        private const val MASTER_KEY_URI = "android-keystore://wateera_field_master_key"
        private const val DEFAULT_AAD = "wateera_sensitive_field"

        fun isEncrypted(value: String): Boolean = value.startsWith(PREFIX)
    }
}

package com.wateera.app.core.security

import android.content.Context
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import com.google.crypto.tink.subtle.AesGcmJce
import com.wateera.app.core.database.WateeraBackupPayload
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hardware-backed Google Tink AES-256-GCM encrypted .wateera backup manager.
 * Zero use of deprecated androidx.security.crypto.
 */
@Singleton
class CryptoBackupManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val headerMagic = "WATEERA_TINK_V2:".toByteArray(Charsets.UTF_8)

    init {
        runCatching { AeadConfig.register() }
    }

    private fun hardwareAead(): Aead {
        val keysetHandle = AndroidKeysetManager.Builder()
            .withSharedPref(context, "wateera_tink_keyset", "wateera_tink_prefs")
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri("android-keystore://wateera_master_key")
            .build()
            .keysetHandle
        return keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    private fun passphraseAead(passphrase: String): Aead {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("wateera::$passphrase".toByteArray(Charsets.UTF_8))
        return AesGcmJce(digest)
    }

    fun exportEncryptedBackup(payload: WateeraBackupPayload, passphrase: String = ""): File {
        val payloadJson = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("backup.json"))
                zos.write(payloadJson)
                zos.closeEntry()
            }
            baos.toByteArray()
        }

        val associatedData = if (passphrase.isBlank()) "device".toByteArray() else "passphrase".toByteArray()
        val encrypted = if (passphrase.isBlank()) {
            hardwareAead().encrypt(zipBytes, associatedData)
        } else {
            passphraseAead(passphrase).encrypt(zipBytes, associatedData)
        }

        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val file = File(dir, "wateera-backup-${System.currentTimeMillis()}.wateera")
        file.outputStream().use { out ->
            out.write(headerMagic)
            out.write(if (passphrase.isBlank()) 0 else 1)
            out.write(encrypted)
        }
        return file
    }

    fun importEncryptedBackup(rawBytes: ByteArray, passphrase: String = ""): Result<WateeraBackupPayload> = runCatching {
        require(rawBytes.size > headerMagic.size + 1) { "ملف النسخة الاحتياطية غير صالح" }
        val mode = rawBytes[headerMagic.size].toInt()
        val cipherBytes = rawBytes.copyOfRange(headerMagic.size + 1, rawBytes.size)
        val zipBytes = if (mode == 1) {
            require(passphrase.isNotBlank()) { "النسخة دي محمية بكلمة سر، اكتبها الأول" }
            passphraseAead(passphrase).decrypt(cipherBytes, "passphrase".toByteArray())
        } else {
            hardwareAead().decrypt(cipherBytes, "device".toByteArray())
        }

        var jsonText = ""
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "backup.json") {
                    jsonText = zis.readBytes().toString(Charsets.UTF_8)
                    break
                }
                entry = zis.nextEntry
            }
        }
        require(jsonText.isNotBlank()) { "تعذر قراءة بيانات النسخة الاحتياطية" }
        json.decodeFromString<WateeraBackupPayload>(jsonText)
    }

    fun listLocalBackups(): List<File> {
        val dir = File(context.filesDir, "backups")
        return dir.listFiles { f -> f.extension == "wateera" }?.sortedByDescending { it.lastModified() }.orEmpty()
    }
}

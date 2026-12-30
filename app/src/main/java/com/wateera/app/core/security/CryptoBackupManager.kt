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
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Versioned cryptographic codec for `.wateera` backup archives.
 *
 * - Format V3 (`WATEERA_KDF_V3:`):
 *   - Mode `0` (Same-Device Hardware Keystore): Tink `AES256_GCM` bound to `android-keystore://wateera_master_key`, AAD `"wateera-v3-device"`.
 *   - Mode `1` (Portable Cross-Device Passphrase): 16-byte `SecureRandom` salt + `PBKDF2WithHmacSHA256` (210,000 iterations, 256-bit key) + `AesGcmJce`, AAD `"wateera-v3-passphrase"`.
 * - Format V2 (`WATEERA_TINK_V2:`):
 *   - Preserved as a read-only backward-compatible importer so historical user backups always restore cleanly.
 */
object PortableBackupCodec {
    internal val HEADER_V3 = "WATEERA_KDF_V3:".toByteArray(Charsets.UTF_8)
    internal val HEADER_V2_LEGACY = "WATEERA_TINK_V2:".toByteArray(Charsets.UTF_8)
    internal const val SALT_BYTES = 16
    internal const val PBKDF2_ITERATIONS = 210_000
    private const val PBKDF2_KEY_BITS = 256
    private const val MAX_UNCOMPRESSED_BYTES = 64 * 1024 * 1024 // 64 MB zip bomb guard

    internal val AAD_V3_DEVICE = "wateera-v3-device".toByteArray(Charsets.UTF_8)
    internal val AAD_V3_PASSPHRASE = "wateera-v3-passphrase".toByteArray(Charsets.UTF_8)
    internal val AAD_V2_DEVICE = "device".toByteArray(Charsets.UTF_8)
    internal val AAD_V2_PASSPHRASE = "passphrase".toByteArray(Charsets.UTF_8)

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val secureRandom = SecureRandom()

    fun derivePbkdf2Aead(passphrase: String, salt: ByteArray, iterations: Int = PBKDF2_ITERATIONS): Aead {
        require(passphrase.isNotBlank()) { "Passphrase must not be blank" }
        require(salt.size == SALT_BYTES) { "Invalid KDF salt length" }
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, PBKDF2_KEY_BITS)
        return try {
            val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            AesGcmJce(keyBytes)
        } finally {
            spec.clearPassword()
        }
    }

    internal fun legacyV2PassphraseAead(passphrase: String): Aead {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("wateera::$passphrase".toByteArray(Charsets.UTF_8))
        return AesGcmJce(digest)
    }

    fun zipPayload(payload: WateeraBackupPayload): ByteArray {
        val payloadJson = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        return ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("backup.json"))
                zos.write(payloadJson)
                zos.closeEntry()
            }
            baos.toByteArray()
        }
    }

    fun unzipPayload(zipBytes: ByteArray): WateeraBackupPayload {
        var jsonText = ""
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "backup.json") {
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val read = zis.read(buf)
                        if (read <= 0) break
                        total += read
                        require(total <= MAX_UNCOMPRESSED_BYTES) { "Backup archive exceeds maximum safe size" }
                        out.write(buf, 0, read)
                    }
                    jsonText = out.toByteArray().toString(Charsets.UTF_8)
                    break
                }
                entry = zis.nextEntry
            }
        }
        require(jsonText.isNotBlank()) { "تعذر قراءة بيانات النسخة الاحتياطية" }
        return json.decodeFromString<WateeraBackupPayload>(jsonText)
    }

    fun encodePassphraseBackupV3(
        payload: WateeraBackupPayload,
        passphrase: String,
        iterations: Int = PBKDF2_ITERATIONS
    ): ByteArray {
        require(passphrase.isNotBlank()) { "Passphrase required for portable backup" }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val zipBytes = zipPayload(payload)
        val cipherBytes = derivePbkdf2Aead(passphrase, salt, iterations).encrypt(zipBytes, AAD_V3_PASSPHRASE)
        return ByteArrayOutputStream(HEADER_V3.size + 1 + SALT_BYTES + cipherBytes.size).use { out ->
            out.write(HEADER_V3)
            out.write(1)
            out.write(salt)
            out.write(cipherBytes)
            out.toByteArray()
        }
    }

    fun decodeBackupBytes(
        rawBytes: ByteArray,
        passphrase: String = "",
        deviceHardwareAeadProvider: (() -> Aead)? = null,
        pbkdf2Iterations: Int = PBKDF2_ITERATIONS
    ): WateeraBackupPayload {
        val isV3 = hasPrefix(rawBytes, HEADER_V3)
        val isV2 = !isV3 && hasPrefix(rawBytes, HEADER_V2_LEGACY)
        require(isV3 || isV2) { "ملف النسخة الاحتياطية غير صالح" }

        val zipBytes = if (isV3) {
            require(rawBytes.size > HEADER_V3.size + 1) { "ملف النسخة الاحتياطية غير مكتمل" }
            val mode = rawBytes[HEADER_V3.size].toInt()
            if (mode == 1) {
                require(passphrase.isNotBlank()) { "النسخة دي محمية بكلمة سر، اكتبها الأول" }
                val saltStart = HEADER_V3.size + 1
                val cipherStart = saltStart + SALT_BYTES
                require(rawBytes.size > cipherStart + 16) { "ملف النسخة الاحتياطية تالف" }
                val salt = rawBytes.copyOfRange(saltStart, cipherStart)
                val cipher = rawBytes.copyOfRange(cipherStart, rawBytes.size)
                derivePbkdf2Aead(passphrase, salt, pbkdf2Iterations).decrypt(cipher, AAD_V3_PASSPHRASE)
            } else if (mode == 0) {
                val hw = requireNotNull(deviceHardwareAeadProvider) { "Device keystore unavailable" }
                val cipher = rawBytes.copyOfRange(HEADER_V3.size + 1, rawBytes.size)
                hw().decrypt(cipher, AAD_V3_DEVICE)
            } else {
                throw IllegalArgumentException("Unsupported backup mode: $mode")
            }
        } else {
            require(rawBytes.size > HEADER_V2_LEGACY.size + 1) { "ملف النسخة الاحتياطية غير صالح" }
            val mode = rawBytes[HEADER_V2_LEGACY.size].toInt()
            val cipher = rawBytes.copyOfRange(HEADER_V2_LEGACY.size + 1, rawBytes.size)
            if (mode == 1) {
                require(passphrase.isNotBlank()) { "النسخة دي محمية بكلمة سر، اكتبها الأول" }
                legacyV2PassphraseAead(passphrase).decrypt(cipher, AAD_V2_PASSPHRASE)
            } else {
                val hw = requireNotNull(deviceHardwareAeadProvider) { "Device keystore unavailable" }
                hw().decrypt(cipher, AAD_V2_DEVICE)
            }
        }

        return unzipPayload(zipBytes)
    }

    private fun hasPrefix(data: ByteArray, prefix: ByteArray): Boolean {
        if (data.size < prefix.size) return false
        for (i in prefix.indices) {
            if (data[i] != prefix[i]) return false
        }
        return true
    }
}

/**
 * Hardware-backed Google Tink AES-256-GCM + PBKDF2-HMAC-SHA256 encrypted `.wateera` backup manager.
 * Zero use of deprecated `androidx.security.crypto`.
 */
@Singleton
class CryptoBackupManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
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

    fun exportEncryptedBackup(payload: WateeraBackupPayload, passphrase: String = ""): File {
        val bytes = if (passphrase.isBlank()) {
            val zipBytes = PortableBackupCodec.zipPayload(payload)
            val encrypted = hardwareAead().encrypt(zipBytes, PortableBackupCodec.AAD_V3_DEVICE)
            ByteArrayOutputStream(PortableBackupCodec.HEADER_V3.size + 1 + encrypted.size).use { out ->
                out.write(PortableBackupCodec.HEADER_V3)
                out.write(0)
                out.write(encrypted)
                out.toByteArray()
            }
        } else {
            PortableBackupCodec.encodePassphraseBackupV3(payload, passphrase)
        }

        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val file = File(dir, "wateera-backup-${System.currentTimeMillis()}.wateera")
        file.writeBytes(bytes)
        return file
    }

    fun importEncryptedBackup(rawBytes: ByteArray, passphrase: String = ""): Result<WateeraBackupPayload> = runCatching {
        PortableBackupCodec.decodeBackupBytes(
            rawBytes = rawBytes,
            passphrase = passphrase,
            deviceHardwareAeadProvider = { hardwareAead() }
        )
    }

    fun listLocalBackups(): List<File> {
        val dir = File(context.filesDir, "backups")
        return dir.listFiles { f -> f.extension == "wateera" }?.sortedByDescending { it.lastModified() }.orEmpty()
    }
}

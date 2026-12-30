package com.wateera.app

import com.wateera.app.core.database.HabitEntity
import com.wateera.app.core.database.NoteEntity
import com.wateera.app.core.database.TaskEntity
import com.wateera.app.core.database.WateeraBackupPayload
import com.wateera.app.core.security.PortableBackupCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream

class CryptoBackupKdfTest {

    private val samplePayload = WateeraBackupPayload(
        version = 2,
        exportedAt = 1798620000000L,
        tasks = listOf(TaskEntity(id = "t1", title = "مراجعة ورد القرآن")),
        habits = listOf(HabitEntity(id = "h1", title = "شرب مياه", type = "QUANTITATIVE", targetValue = 8)),
        notes = listOf(NoteEntity(id = "n1", title = "خطة الأسبوع", plainPreview = "ملاحظة تجريبية"))
    )

    @Test
    fun v3PassphraseBackup_roundTripsAndUsesUniqueRandomSalt() {
        val pass = "Wateera-Strong-Pass#2026"
        val enc1 = PortableBackupCodec.encodePassphraseBackupV3(samplePayload, pass, iterations = 10_000)
        val enc2 = PortableBackupCodec.encodePassphraseBackupV3(samplePayload, pass, iterations = 10_000)

        // Identical payload + identical passphrase MUST produce distinct ciphertexts due to 16-byte random salt
        assertFalse(enc1.contentEquals(enc2))

        val restored = PortableBackupCodec.decodeBackupBytes(enc1, pass, pbkdf2Iterations = 10_000)
        assertEquals(1, restored.tasks.size)
        assertEquals("مراجعة ورد القرآن", restored.tasks.first().title)
        assertEquals(8, restored.habits.first().targetValue)
        assertEquals("خطة الأسبوع", restored.notes.first().title)
    }

    @Test
    fun v3PassphraseBackup_rejectsWrongPassphraseAndTamperedCiphertext() {
        val enc = PortableBackupCodec.encodePassphraseBackupV3(samplePayload, "correct-passphrase", iterations = 10_000)

        assertThrows(Exception::class.java) {
            PortableBackupCodec.decodeBackupBytes(enc, "wrong-passphrase", pbkdf2Iterations = 10_000)
        }

        val tampered = enc.copyOf().also { it[it.lastIndex] = (it[it.lastIndex].toInt() xor 0xFF).toByte() }
        assertThrows(Exception::class.java) {
            PortableBackupCodec.decodeBackupBytes(tampered, "correct-passphrase", pbkdf2Iterations = 10_000)
        }
    }

    @Test
    fun v3Decoder_rejectsUnknownMagicHeader() {
        val bogus = "NOT_A_WATEERA_FILE:12345678901234567890".toByteArray(Charsets.UTF_8)
        assertThrows(IllegalArgumentException::class.java) {
            PortableBackupCodec.decodeBackupBytes(bogus, "any")
        }
    }

    @Test
    fun legacyV2PassphraseBackup_remainsBackwardCompatible() {
        val pass = "legacy-2026-pass"
        val zipBytes = PortableBackupCodec.zipPayload(samplePayload)
        val legacyCipher = PortableBackupCodec.legacyV2PassphraseAead(pass)
            .encrypt(zipBytes, PortableBackupCodec.AAD_V2_PASSPHRASE)
        val legacyRaw = ByteArrayOutputStream().use { out ->
            out.write(PortableBackupCodec.HEADER_V2_LEGACY)
            out.write(1)
            out.write(legacyCipher)
            out.toByteArray()
        }

        val restored = PortableBackupCodec.decodeBackupBytes(legacyRaw, pass)
        assertEquals("مراجعة ورد القرآن", restored.tasks.first().title)
        assertEquals("شرب مياه", restored.habits.first().title)
    }
}

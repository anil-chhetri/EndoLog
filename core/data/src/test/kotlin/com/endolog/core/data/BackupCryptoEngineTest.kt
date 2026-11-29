package com.endolog.core.data

import com.endolog.core.data.backup.Argon2Config
import com.endolog.core.data.backup.BackupCryptoEngine
import com.endolog.core.data.backup.DecryptedBackupPayload
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCryptoEngineTest {

  private val crypto = BackupCryptoEngine()
  private val fastTestConfig = Argon2Config(memoryKiB = 4096, iterations = 1, parallelism = 1)

  @Test
  fun encryptAndDecrypt_validPassphrase_roundTripsAndHidesPlaintext() {
    val secretText = """{"schemaVersion":2,"profiles":[{"id":"primary_profile","marker":"SECRET_ENDO_DATA"}]}"""
    val plaintext = secretText.toByteArray(Charsets.UTF_8)
    val encrypted =
      crypto.encrypt(
        plaintext = plaintext,
        passphraseChars = "correct-horse-battery-staple".toCharArray(),
        argon2Config = fastTestConfig,
      )

    val encryptedAsString = encrypted.toString(Charsets.ISO_8859_1)
    assertFalse(encryptedAsString.contains("SECRET_ENDO_DATA"))
    assertFalse(encryptedAsString.contains("SQLite format 3"))

    val decrypted =
      crypto.decrypt(
        encryptedBlob = encrypted,
        passphraseChars = "correct-horse-battery-staple".toCharArray(),
      )
    assertTrue(decrypted is DecryptedBackupPayload.Success)
    assertArrayEquals(plaintext, (decrypted as DecryptedBackupPayload.Success).plaintextBytes)
  }

  @Test
  fun decrypt_wrongPassphrase_failsClosedWithoutLeakingPlaintext() {
    val plaintext = "sensitive clinical snapshot".toByteArray(Charsets.UTF_8)
    val encrypted =
      crypto.encrypt(
        plaintext = plaintext,
        passphraseChars = "right-passphrase-1234".toCharArray(),
        argon2Config = fastTestConfig,
      )

    val result =
      crypto.decrypt(
        encryptedBlob = encrypted,
        passphraseChars = "wrong-passphrase-9999".toCharArray(),
      )
    assertTrue(result is DecryptedBackupPayload.InvalidPassphrase)
  }

  @Test
  fun decrypt_tamperedCiphertextOrHeader_failsClosed() {
    val encrypted =
      crypto.encrypt(
        plaintext = "clinical payload".toByteArray(Charsets.UTF_8),
        passphraseChars = "strong-passphrase-1234".toCharArray(),
        argon2Config = fastTestConfig,
      )

    val tamperedBody = encrypted.copyOf()
    tamperedBody[tamperedBody.lastIndex] = (tamperedBody.last().toInt() xor 0xFF).toByte()
    assertTrue(
      crypto.decrypt(tamperedBody, "strong-passphrase-1234".toCharArray())
        is DecryptedBackupPayload.InvalidPassphrase,
    )

    val corruptedMagic = "NOT_A_VALID_FILE_TOO_LONG_HEADER_BYTES_PADDING_XYZ".toByteArray()
    assertTrue(
      crypto.decrypt(corruptedMagic, "strong-passphrase-1234".toCharArray())
        is DecryptedBackupPayload.CorruptedOrUnsupportedFile,
    )
  }
}

package com.endolog.core.data.backup

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters

data class Argon2Config(
  val memoryKiB: Int = DEFAULT_MEMORY_KIB,
  val iterations: Int = DEFAULT_ITERATIONS,
  val parallelism: Int = DEFAULT_PARALLELISM,
) {
  companion object {
    const val DEFAULT_MEMORY_KIB = 32_768
    const val DEFAULT_ITERATIONS = 3
    const val DEFAULT_PARALLELISM = 1
  }
}

sealed interface DecryptedBackupPayload {
  data class Success(val plaintextBytes: ByteArray) : DecryptedBackupPayload

  data object InvalidPassphrase : DecryptedBackupPayload

  data object CorruptedOrUnsupportedFile : DecryptedBackupPayload
}

/**
 * Encrypts and decrypts EndoLog backup archives with Argon2id + AES-256-GCM (M1 T05).
 * Passphrases are never logged or stored on disk, and transient key bytes are zeroed after use.
 */
@Singleton
class BackupCryptoEngine @Inject constructor() {

  private val secureRandom = SecureRandom()

  fun encrypt(
    plaintext: ByteArray,
    passphraseChars: CharArray,
    argon2Config: Argon2Config = Argon2Config(),
  ): ByteArray {
    val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
    val nonce = ByteArray(NONCE_BYTES).also { secureRandom.nextBytes(it) }
    val derivedKey = deriveKey(passphraseChars, salt, argon2Config)

    return try {
      val header = buildHeader(salt, nonce, argon2Config)
      val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
      val keySpec = SecretKeySpec(derivedKey, "AES")
      cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, nonce))
      cipher.updateAAD(header)
      val ciphertext = cipher.doFinal(plaintext)
      ByteBuffer.allocate(header.size + ciphertext.size)
        .put(header)
        .put(ciphertext)
        .array()
    } finally {
      derivedKey.fill(0)
    }
  }

  fun decrypt(
    encryptedBlob: ByteArray,
    passphraseChars: CharArray,
  ): DecryptedBackupPayload {
    if (encryptedBlob.size < MIN_BLOB_BYTES) {
      return DecryptedBackupPayload.CorruptedOrUnsupportedFile
    }
    val buffer = ByteBuffer.wrap(encryptedBlob)
    val magic = ByteArray(MAGIC_BYTES.size)
    buffer.get(magic)
    if (!magic.contentEquals(MAGIC_BYTES)) {
      return DecryptedBackupPayload.CorruptedOrUnsupportedFile
    }
    val formatVersion = buffer.get()
    if (formatVersion != FORMAT_VERSION) {
      return DecryptedBackupPayload.CorruptedOrUnsupportedFile
    }

    val memoryKiB = buffer.int
    val iterations = buffer.int
    val parallelism = buffer.int
    if (memoryKiB <= 0 || iterations <= 0 || parallelism <= 0 || memoryKiB > MAX_ALLOWED_MEMORY_KIB) {
      return DecryptedBackupPayload.CorruptedOrUnsupportedFile
    }

    val salt = ByteArray(SALT_BYTES)
    buffer.get(salt)
    val nonce = ByteArray(NONCE_BYTES)
    buffer.get(nonce)

    val headerSize = buffer.position()
    val header = encryptedBlob.copyOfRange(0, headerSize)
    val ciphertext = ByteArray(buffer.remaining())
    buffer.get(ciphertext)

    val config = Argon2Config(memoryKiB = memoryKiB, iterations = iterations, parallelism = parallelism)
    val derivedKey = deriveKey(passphraseChars, salt, config)
    return try {
      val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
      val keySpec = SecretKeySpec(derivedKey, "AES")
      cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, nonce))
      cipher.updateAAD(header)
      val plaintext = cipher.doFinal(ciphertext)
      DecryptedBackupPayload.Success(plaintext)
    } catch (_: AEADBadTagException) {
      DecryptedBackupPayload.InvalidPassphrase
    } catch (_: Exception) {
      DecryptedBackupPayload.CorruptedOrUnsupportedFile
    } finally {
      derivedKey.fill(0)
    }
  }

  private fun deriveKey(
    passphraseChars: CharArray,
    salt: ByteArray,
    config: Argon2Config,
  ): ByteArray {
    val params =
      Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
        .withVersion(Argon2Parameters.ARGON2_VERSION_13)
        .withSalt(salt)
        .withMemoryAsKB(config.memoryKiB)
        .withIterations(config.iterations)
        .withParallelism(config.parallelism)
        .build()
    val generator = Argon2BytesGenerator()
    generator.init(params)
    val output = ByteArray(KEY_BYTES)
    generator.generateBytes(passphraseChars, output)
    return output
  }

  private fun buildHeader(
    salt: ByteArray,
    nonce: ByteArray,
    config: Argon2Config,
  ): ByteArray =
    ByteBuffer.allocate(HEADER_BYTES)
      .put(MAGIC_BYTES)
      .put(FORMAT_VERSION)
      .putInt(config.memoryKiB)
      .putInt(config.iterations)
      .putInt(config.parallelism)
      .put(salt)
      .put(nonce)
      .array()

  companion object {
    private val MAGIC_BYTES = "ENDOLOG_BK_V1".toByteArray(Charsets.US_ASCII)
    private const val FORMAT_VERSION: Byte = 1
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val KEY_BYTES = 32
    private const val GCM_TAG_BITS = 128
    private const val HEADER_BYTES = 13 + 1 + 12 + SALT_BYTES + NONCE_BYTES
    private const val MIN_BLOB_BYTES = HEADER_BYTES + 16
    private const val MAX_ALLOWED_MEMORY_KIB = 262_144
    private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
  }
}

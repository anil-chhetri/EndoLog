package com.endolog.core.data.security

import java.io.File
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Encrypts and decrypts voice note audio binaries at rest using a per-file 256-bit AES-GCM key
 * wrapped by KeyManager's Keystore-backed MasterKeyCipher.
 *
 * Files are written strictly to KeyManager.encryptedAudioDirectory() with neutral UUID filenames.
 * Zero plaintext audio bytes ever touch disk.
 */
@Singleton
class EncryptedAudioStorage(
  private val audioDirectoryProvider: () -> File,
  private val masterKeyCipher: MasterKeyCipher,
) {
  @Inject
  constructor(
    keyManager: KeyManager,
    masterKeyCipher: MasterKeyCipher,
  ) : this(
    audioDirectoryProvider = { keyManager.encryptedAudioDirectory() },
    masterKeyCipher = masterKeyCipher,
  )

  private val secureRandom = SecureRandom()

  fun saveEncryptedAudio(plaintextAudio: ByteArray): String {
    val fileName = "${UUID.randomUUID()}.enc"
    val fileKey =
      KeyGenerator.getInstance("AES").apply {
        init(FILE_KEY_BITS, secureRandom)
      }.generateKey()
    val rawFileKey = fileKey.encoded
    val wrappedKey = masterKeyCipher.encrypt(rawFileKey)
    rawFileKey.fill(0)

    val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, fileKey, GCMParameterSpec(GCM_TAG_BITS, iv))
    val ciphertext = cipher.doFinal(plaintextAudio)

    val output =
      ByteBuffer.allocate(4 + wrappedKey.size + iv.size + ciphertext.size)
        .putInt(wrappedKey.size)
        .put(wrappedKey)
        .put(iv)
        .put(ciphertext)
        .array()

    val dir = audioDirectoryProvider().apply { mkdirs() }
    val targetFile = File(dir, fileName)
    targetFile.writeBytes(output)
    return fileName
  }

  fun readDecryptedAudio(encryptedAudioFileName: String): ByteArray? {
    val file = safeAudioFile(encryptedAudioFileName) ?: return null
    if (!file.exists()) return null

    val blob = file.readBytes()
    if (blob.size < 4 + GCM_IV_BYTES) return null

    val buffer = ByteBuffer.wrap(blob)
    val wrappedKeySize = buffer.int
    if (wrappedKeySize <= 0 || wrappedKeySize > buffer.remaining() - GCM_IV_BYTES) return null

    val wrappedKey = ByteArray(wrappedKeySize)
    buffer.get(wrappedKey)
    val iv = ByteArray(GCM_IV_BYTES)
    buffer.get(iv)
    val ciphertext = ByteArray(buffer.remaining())
    buffer.get(ciphertext)

    val rawFileKey = masterKeyCipher.decrypt(wrappedKey)
    return try {
      val fileKey = SecretKeySpec(rawFileKey, "AES")
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, fileKey, GCMParameterSpec(GCM_TAG_BITS, iv))
      cipher.doFinal(ciphertext)
    } finally {
      rawFileKey.fill(0)
    }
  }

  fun deleteAudioFile(encryptedAudioFileName: String) {
    val file = safeAudioFile(encryptedAudioFileName) ?: return
    if (file.exists()) {
      val size = file.length().toInt().coerceAtLeast(64)
      runCatching { file.writeBytes(ByteArray(size)) }
      file.delete()
    }
  }

  private fun safeAudioFile(fileName: String): File? {
    if (fileName.isBlank() || fileName.contains('/') || fileName.contains('\\') || fileName.contains("..")) {
      return null
    }
    return File(audioDirectoryProvider(), fileName)
  }

  companion object {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val FILE_KEY_BITS = 256
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
  }
}

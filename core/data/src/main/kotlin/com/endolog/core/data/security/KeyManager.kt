package com.endolog.core.data.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

interface MasterKeyCipher {
  val isKeystoreBacked: Boolean

  fun encrypt(plaintext: ByteArray): ByteArray

  fun decrypt(blob: ByteArray): ByteArray

  fun deleteMasterKey()
}

class AndroidKeyStoreMasterCipher @Inject constructor() : MasterKeyCipher {

  override val isKeystoreBacked: Boolean = true

  override fun encrypt(plaintext: ByteArray): ByteArray {
    val secretKey = getOrCreateKey()
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, secretKey)
    val iv = cipher.iv
    val ciphertext = cipher.doFinal(plaintext)
    return ByteBuffer.allocate(4 + iv.size + ciphertext.size)
      .putInt(iv.size)
      .put(iv)
      .put(ciphertext)
      .array()
  }

  override fun decrypt(blob: ByteArray): ByteArray {
    val buffer = ByteBuffer.wrap(blob)
    val ivLength = buffer.int
    require(ivLength in 12..32) { "Invalid IV length in wrapped key blob." }
    val iv = ByteArray(ivLength)
    buffer.get(iv)
    val ciphertext = ByteArray(buffer.remaining())
    buffer.get(ciphertext)
    val secretKey = getOrCreateKey()
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
    return cipher.doFinal(ciphertext)
  }

  override fun deleteMasterKey() {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    if (keyStore.containsAlias(KEY_ALIAS)) {
      keyStore.deleteEntry(KEY_ALIAS)
    }
  }

  private fun getOrCreateKey(): SecretKey {
    val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val keyGenerator =
      KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
    val spec =
      KeyGenParameterSpec.Builder(
        KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
      )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .setRandomizedEncryptionRequired(true)
        .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
  }

  companion object {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "endolog_sqlcipher_master_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
  }
}

/**
 * Single KeyManager in :core:data (Security Guide §3).
 * Generates a 256-bit random SQLCipher passphrase and wraps it with Android Keystore AES-256-GCM.
 */
@Singleton
class KeyManager @Inject constructor(
  @ApplicationContext private val context: Context,
  private val masterKeyCipher: MasterKeyCipher,
) {
  private val lock = Any()
  private val secureRandom = SecureRandom()

  val isKeystoreBacked: Boolean
    get() = masterKeyCipher.isKeystoreBacked

  fun getOrCreateDatabasePassphrase(): ByteArray =
    synchronized(lock) {
      val keyFile = wrappedKeyFile()
      if (keyFile.exists()) {
        val blob = keyFile.readBytes()
        if (blob.isNotEmpty()) {
          return@synchronized masterKeyCipher.decrypt(blob)
        }
      }

      val rawPassphrase = ByteArray(PASSPHRASE_BYTES)
      secureRandom.nextBytes(rawPassphrase)
      val wrapped = masterKeyCipher.encrypt(rawPassphrase)
      keyFile.parentFile?.mkdirs()
      keyFile.writeBytes(wrapped)
      rawPassphrase
    }

  fun encryptedAudioDirectory(): File =
    File(context.filesDir, ENCRYPTED_AUDIO_DIR).apply { mkdirs() }

  fun deleteAllKeyMaterialAndAudio() =
    synchronized(lock) {
      val keyFile = wrappedKeyFile()
      if (keyFile.exists()) {
        val size = keyFile.length().toInt().coerceAtLeast(64)
        keyFile.writeBytes(ByteArray(size))
        keyFile.delete()
      }
      encryptedAudioDirectory().deleteRecursively()
      File(context.filesDir, EXPORTS_DIR).deleteRecursively()
      runCatching { masterKeyCipher.deleteMasterKey() }
    }

  private fun wrappedKeyFile(): File = File(context.filesDir, WRAPPED_KEY_FILE)

  companion object {
    private const val PASSPHRASE_BYTES = 32
    private const val WRAPPED_KEY_FILE = "keystore_wrapped_db_key.bin"
    private const val ENCRYPTED_AUDIO_DIR = "encrypted_audio"
    private const val EXPORTS_DIR = "exports"
  }
}

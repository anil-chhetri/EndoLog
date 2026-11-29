package com.example

import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.endolog.core.data.db.DatabaseOpenHelperFactoryProvider
import com.endolog.core.data.di.SecurityDataBindingsModule
import com.endolog.core.data.security.MasterKeyCipher
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Singleton

/**
 * Replaces native SQLCipher and AndroidKeyStore hardware bindings ONLY in Robolectric host JVM tests
 * where libsqlcipher.so and AndroidKeyStore provider are unavailable. Production APKs always use
 * SecurityDataBindingsModule (SQLCipher + AndroidKeyStore).
 */
@Module
@TestInstallIn(
  components = [SingletonComponent::class],
  replaces = [SecurityDataBindingsModule::class],
)
object TestSecurityModule {

  @Provides
  @Singleton
  fun provideTestMasterKeyCipher(): MasterKeyCipher =
    object : MasterKeyCipher {
      override val isKeystoreBacked: Boolean = false
      private val key =
        KeyGenerator.getInstance("AES").apply { init(256, SecureRandom()) }.generateKey()
      private val random = SecureRandom()

      override fun encrypt(plaintext: ByteArray): ByteArray {
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        return iv + cipher.doFinal(plaintext)
      }

      override fun decrypt(blob: ByteArray): ByteArray {
        val iv = blob.copyOfRange(0, 12)
        val body = blob.copyOfRange(12, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(body)
      }

      override fun deleteMasterKey() = Unit
    }

  @Provides
  @Singleton
  fun provideTestDatabaseFactoryProvider(): DatabaseOpenHelperFactoryProvider =
    object : DatabaseOpenHelperFactoryProvider {
      override val isSqlCipherEnabled: Boolean = false

      override fun createFactory(): SupportSQLiteOpenHelper.Factory =
        FrameworkSQLiteOpenHelperFactory()
    }
}

package com.endolog.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.endolog.core.data.security.KeyManager
import com.endolog.core.data.security.MasterKeyCipher
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class M6ExportCleanupTest {

  private val fakeCipher =
    object : MasterKeyCipher {
      override val isKeystoreBacked: Boolean = false
      override fun encrypt(plaintext: ByteArray): ByteArray = plaintext
      override fun decrypt(blob: ByteArray): ByteArray = blob
      override fun deleteMasterKey() = Unit
    }

  @Test
  fun deleteAllKeyMaterialAndAudio_alsoDeletesClinicianExportPdfs() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val exportDir = File(context.filesDir, "exports/snapshot-123")
    exportDir.mkdirs()
    val exportFile = File(exportDir, "EndoLog_2026-12-01_Summary.pdf")
    exportFile.writeText("PDF-PLACEHOLDER")
    assertTrue(exportFile.exists())

    val keyManager = KeyManager(context, fakeCipher)
    keyManager.deleteAllKeyMaterialAndAudio()

    assertFalse(exportFile.exists())
    assertFalse(File(context.filesDir, "exports").exists())
  }
}

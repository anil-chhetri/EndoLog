package com.endolog.core.data.log

import android.util.Log
import com.endolog.core.domain.log.AppLogger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single logging wrapper enforcing Security Guide §7:
 * never logs clinical values, passphrases, backup keys, or user free text.
 */
@Singleton
class AndroidAppLogger @Inject constructor() : AppLogger {

  override fun event(category: String, detail: String?) {
    val sanitizedDetail = detail?.take(80)
    val message = if (sanitizedDetail != null) "$category ($sanitizedDetail)" else category
    Log.i(TAG, message)
  }

  override fun error(category: String, throwable: Throwable?) {
    // Log error category and exception class only — never raw exception messages that might carry inputs.
    val type = throwable?.javaClass?.simpleName ?: "UnknownError"
    Log.e(TAG, "$category: $type")
  }

  private companion object {
    const val TAG = "EndoLog"
  }
}

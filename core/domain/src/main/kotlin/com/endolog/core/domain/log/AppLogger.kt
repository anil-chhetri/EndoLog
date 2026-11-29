package com.endolog.core.domain.log

/**
 * Privacy-safe logging contract (Security Guide §7).
 * Implementations must only record non-clinical event categories, opaque IDs, or counts.
 * Never log pain, bleeding, mood, fertility, drug names, Top Question text, or transcripts.
 */
interface AppLogger {
  fun event(category: String, detail: String? = null)

  fun error(category: String, throwable: Throwable? = null)
}

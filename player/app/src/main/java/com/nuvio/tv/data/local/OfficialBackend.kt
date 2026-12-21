package com.nuvio.tv.data.local

/**
 * Arda builds made without the Nuvio backend secrets must still open: the Supabase client refuses a blank URL, so a
 * build without them points at a reserved, never-resolving host instead. Login and sync then fail like being offline,
 * and add-ons and playback keep working.
 */
object OfficialBackend {
    const val UNCONFIGURED_URL = "https://unconfigured.invalid"
    const val UNCONFIGURED_KEY = "unconfigured"

    fun url(raw: String): String = raw.trim().trimEnd('/').ifBlank { UNCONFIGURED_URL }

    fun key(raw: String): String = raw.trim().ifBlank { UNCONFIGURED_KEY }

    fun isConfigured(rawUrl: String, rawKey: String): Boolean = rawUrl.isNotBlank() && rawKey.isNotBlank()
}

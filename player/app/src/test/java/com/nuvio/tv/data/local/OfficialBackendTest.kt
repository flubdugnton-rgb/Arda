package com.nuvio.tv.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfficialBackendTest {
    @Test
    fun `configured url is trimmed and kept`() {
        assertEquals("https://example.supabase.co", OfficialBackend.url(" https://example.supabase.co/ "))
        assertTrue(OfficialBackend.isConfigured("https://example.supabase.co", "anon"))
    }

    @Test
    fun `blank url and key fall back to a placeholder the client accepts`() {
        assertEquals(OfficialBackend.UNCONFIGURED_URL, OfficialBackend.url(""))
        assertEquals(OfficialBackend.UNCONFIGURED_KEY, OfficialBackend.key("  "))
        assertTrue(OfficialBackend.UNCONFIGURED_URL.startsWith("https://"))
    }

    @Test
    fun `build without secrets is reported as not configured`() {
        assertFalse(OfficialBackend.isConfigured("", ""))
        assertFalse(OfficialBackend.isConfigured("https://example.supabase.co", ""))
    }
}

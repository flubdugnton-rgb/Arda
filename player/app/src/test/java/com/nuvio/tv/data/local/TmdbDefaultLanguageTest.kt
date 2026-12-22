package com.nuvio.tv.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class TmdbDefaultLanguageTest {
    @Test
    fun `metadata follows the app's language`() {
        mapOf(
            "pt-BR" to "pt-BR", "pt" to "pt-BR", "pt_BR" to "pt-BR", "pt-PT" to "pt-PT",
            "en-US" to "en", "en" to "en", "es-419" to "es-419", "es-ES" to "es", "fr-CA" to "fr", "" to "en"
        ).forEach { (tag, expected) -> assertEquals(tag, expected, defaultTmdbLanguage(tag)) }
    }
}

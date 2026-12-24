package com.aegiswg.vpn

import com.aegiswg.vpn.data.ConfigUrlImporter
import com.aegiswg.vpn.data.UrlValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigUrlImporterTest {

    @Test
    fun acceptsValidHttpAndHttpsUrls() {
        val https = ConfigUrlImporter.validateUrl("https://example.com/configs/germany.conf")
        assertTrue(https is UrlValidationResult.Valid)
        assertEquals("germany", (https as UrlValidationResult.Valid).suggestedName)

        val http = ConfigUrlImporter.validateUrl("http://192.168.1.1:8080/wg0.conf?token=abc")
        assertTrue(http is UrlValidationResult.Valid)
        assertEquals("wg0", (http as UrlValidationResult.Valid).suggestedName)
    }

    @Test
    fun rejectsUnsupportedAndEmptyUrls() {
        assertTrue(ConfigUrlImporter.validateUrl("") is UrlValidationResult.Invalid)
        assertTrue(ConfigUrlImporter.validateUrl("ftp://example.com/wg0.conf") is UrlValidationResult.Invalid)
        assertTrue(ConfigUrlImporter.validateUrl("file:///sdcard/wg0.conf") is UrlValidationResult.Invalid)
        assertTrue(ConfigUrlImporter.validateUrl("https://") is UrlValidationResult.Invalid)
    }

    @Test
    fun fallsBackToHostWhenPathIsEmpty() {
        assertEquals(
            "vpn.example.org",
            ConfigUrlImporter.suggestProfileNameFromUrl("https://www.vpn.example.org/")
        )
    }
}

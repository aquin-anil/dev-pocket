package com.example

import com.example.domain.DevToolsEngine
import com.example.domain.LearningCatalog
import com.example.domain.QrCodeGenerator
import com.example.features.tools.ToolsRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DevToolsEngineTest {

    @Test
    fun `tools registry contains all 46 requested tools`() {
        assertEquals(46, ToolsRegistry.allTools.size)
    }

    @Test
    fun `learning catalog contains all 14 courses`() {
        assertEquals(14, LearningCatalog.courses.size)
    }

    @Test
    fun `json formatter validator and minifier work accurately`() {
        val raw = """{"name":"DevPocket","tools":46}"""
        val formatted = DevToolsEngine.formatJson(raw).getOrThrow()
        assertTrue(formatted.contains("\n"))
        val minified = DevToolsEngine.minifyJson(formatted).getOrThrow()
        assertFalse(minified.contains("\n"))
        assertTrue(DevToolsEngine.validateJson(raw).getOrThrow().contains("Valid JSON"))
        assertTrue(DevToolsEngine.validateJson("{bad").isFailure)
    }

    @Test
    fun `base64 and url encode decode roundtrip`() {
        val text = "Hello DevPocket & Kotlin!"
        val b64 = DevToolsEngine.encodeBase64(text).getOrThrow()
        assertEquals(text, DevToolsEngine.decodeBase64(b64).getOrThrow())

        val urlEnc = DevToolsEngine.encodeUrl(text).getOrThrow()
        assertEquals(text, DevToolsEngine.decodeUrl(urlEnc).getOrThrow())
    }

    @Test
    fun `hash generator produces expected SHA-256`() {
        val hashes = DevToolsEngine.generateHashes("devpocket")
        assertEquals(64, hashes["SHA-256"]?.length)
        assertEquals(32, hashes["MD5"]?.length)
    }

    @Test
    fun `case converter transforms formats correctly`() {
        val out = DevToolsEngine.convertCases("hello dev pocket")
        assertEquals("helloDevPocket", out["camelCase"])
        assertEquals("hello_dev_pocket", out["snake_case"])
        assertEquals("hello-dev-pocket", out["kebab-case"])
    }

    @Test
    fun `color converter parses hex and computes rgb and hsl`() {
        val (_, summary) = DevToolsEngine.convertColor("#06B6D4").getOrThrow()
        assertTrue(summary.contains("HEX: #06B6D4"))
        assertTrue(summary.contains("rgb(6, 182, 212)"))
    }

    @Test
    fun `jwt decoder parses header and payload`() {
        val jwt = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ1c2VyMTIzIn0.sig"
        val decoded = DevToolsEngine.decodeJwt(jwt).getOrThrow()
        assertTrue(decoded.contains("HS256"))
        assertTrue(decoded.contains("user123"))
    }

    @Test
    fun `version comparator handles semver ordering`() {
        assertTrue(DevToolsEngine.compareVersions("2.0.0", "1.9.9").getOrThrow().contains("(>)"))
        assertTrue(DevToolsEngine.compareVersions("1.2.3", "1.2.3").getOrThrow().contains("(=)"))
        assertTrue(DevToolsEngine.compareVersions("1.0.0-alpha", "1.0.0").getOrThrow().contains("(<)"))
    }

    @Test
    fun `qr code generator builds valid square matrix`() {
        val qr = QrCodeGenerator.generate("https://devpocket.app").getOrThrow()
        assertTrue(qr.size >= 21)
        assertEquals(qr.size * qr.size, qr.modules.size)
    }
}

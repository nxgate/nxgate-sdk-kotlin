package com.nxgate.sdk

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class HmacSignerTest {

    private val signer = HmacSigner(
        hmacSecret = "test-hmac-secret-key",
        clientId = "test_client_id",
    )

    @Test
    fun `deve gerar assinatura deterministica`() {
        val sig1 = signer.computeSignature("POST", "/pix/gerar", "ts1", "nonce1", """{"valor":100}""")
        val sig2 = signer.computeSignature("POST", "/pix/gerar", "ts1", "nonce1", """{"valor":100}""")
        assertEquals(sig1, sig2)
    }

    @Test
    fun `deve gerar assinaturas diferentes para payloads diferentes`() {
        val sig1 = signer.computeSignature("POST", "/pix/gerar", "ts1", "nonce1", """{"valor":100}""")
        val sig2 = signer.computeSignature("POST", "/pix/gerar", "ts1", "nonce1", """{"valor":200}""")
        assertTrue(sig1 != sig2)
    }

    @Test
    fun `deve gerar assinaturas diferentes para metodos diferentes`() {
        val sig1 = signer.computeSignature("GET", "/v1/balance", "ts1", "nonce1", null)
        val sig2 = signer.computeSignature("POST", "/v1/balance", "ts1", "nonce1", null)
        assertTrue(sig1 != sig2)
    }

    @Test
    fun `sign deve retornar headers corretos`() {
        val headers = signer.sign("POST", "/pix/gerar", """{"valor":100}""")

        assertEquals(4, headers.size)
        assertEquals("test_client_id", headers["X-Client-ID"])
        assertNotNull(headers["X-HMAC-Signature"])
        assertNotNull(headers["X-HMAC-Timestamp"])
        assertNotNull(headers["X-HMAC-Nonce"])
    }

    @Test
    fun `deve tratar body nulo como string vazia`() {
        val sig = signer.computeSignature("GET", "/v1/balance", "ts1", "nonce1", null)
        assertNotNull(sig)
        assertTrue(sig.isNotBlank())
    }

    @Test
    fun `assinatura deve ser base64 valido`() {
        val sig = signer.computeSignature("POST", "/pix/gerar", "ts1", "nonce1", "body")
        // Base64 only contains A-Z, a-z, 0-9, +, /, =
        assertTrue(sig.matches(Regex("^[A-Za-z0-9+/=]+$")))
    }

    @Test
    fun `assinatura deve ser consistente com payload formatado`() {
        // Verifica que o payload e montado como METHOD\nPATH\nTIMESTAMP\nNONCE\nBODY
        val sig = signer.computeSignature(
            method = "post",   // deve ser convertido para uppercase
            path = "/pix/gerar",
            timestamp = "2024-01-01T00:00:00.000Z",
            nonce = "test-nonce",
            body = """{"valor":100}""",
        )

        val sigUpper = signer.computeSignature(
            method = "POST",
            path = "/pix/gerar",
            timestamp = "2024-01-01T00:00:00.000Z",
            nonce = "test-nonce",
            body = """{"valor":100}""",
        )

        assertEquals(sig, sigUpper, "Metodo deve ser normalizado para uppercase")
    }
}

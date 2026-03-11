package com.nxgate.sdk

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class NXGateConfigTest {

    @Test
    fun `deve criar config com valores padrao`() {
        val config = nxgateConfig {
            clientId = "test_id"
            clientSecret = "test_secret"
        }

        assertEquals("test_id", config.clientId)
        assertEquals("test_secret", config.clientSecret)
        assertEquals("https://api.nxgate.com.br", config.baseUrl)
        assertEquals(2, config.maxRetries)
        assertEquals(10.seconds, config.connectTimeout)
        assertEquals(30.seconds, config.requestTimeout)
        assertNull(config.hmacSecret)
        assertFalse(config.hasHmacSecret)
    }

    @Test
    fun `deve criar config com hmac secret`() {
        val config = nxgateConfig {
            clientId = "test_id"
            clientSecret = "test_secret"
            hmacSecret = "hmac_key"
        }

        assertEquals("hmac_key", config.hmacSecret)
        assertTrue(config.hasHmacSecret)
    }

    @Test
    fun `deve criar config com valores customizados`() {
        val config = nxgateConfig {
            clientId = "custom_id"
            clientSecret = "custom_secret"
            baseUrl = "https://custom.api.com"
            maxRetries = 5
            connectTimeout = 5.seconds
            requestTimeout = 60.seconds
        }

        assertEquals("https://custom.api.com", config.baseUrl)
        assertEquals(5, config.maxRetries)
        assertEquals(5.seconds, config.connectTimeout)
        assertEquals(60.seconds, config.requestTimeout)
    }

    @Test
    fun `deve falhar sem clientId`() {
        assertFailsWith<IllegalArgumentException> {
            nxgateConfig {
                clientId = ""
                clientSecret = "secret"
            }
        }
    }

    @Test
    fun `deve falhar sem clientSecret`() {
        assertFailsWith<IllegalArgumentException> {
            nxgateConfig {
                clientId = "id"
                clientSecret = ""
            }
        }
    }

    @Test
    fun `deve falhar com maxRetries negativo`() {
        assertFailsWith<IllegalArgumentException> {
            nxgateConfig {
                clientId = "id"
                clientSecret = "secret"
                maxRetries = -1
            }
        }
    }

    @Test
    fun `deve remover barra final da baseUrl`() {
        val config = nxgateConfig {
            clientId = "id"
            clientSecret = "secret"
            baseUrl = "https://api.test.com/"
        }
        assertEquals("https://api.test.com", config.baseUrl)
    }

    @Test
    fun `data class deve suportar copy`() {
        val original = nxgateConfig {
            clientId = "id"
            clientSecret = "secret"
        }
        val copy = original.copy(clientId = "new_id")
        assertEquals("new_id", copy.clientId)
        assertEquals("secret", copy.clientSecret)
    }
}

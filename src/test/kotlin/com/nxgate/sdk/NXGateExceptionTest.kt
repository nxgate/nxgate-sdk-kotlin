package com.nxgate.sdk

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class NXGateExceptionTest {

    @Test
    fun `deve criar excecao com codigo HTTP`() {
        val ex = NXGateException(
            code = 400,
            title = "Bad Request",
            description = "Campo valor invalido",
            status = "error",
        )

        assertEquals(400, ex.code)
        assertEquals("Bad Request", ex.title)
        assertEquals("Campo valor invalido", ex.description)
        assertEquals("error", ex.status)
        assertTrue(ex.message!!.contains("400"))
        assertTrue(ex.message!!.contains("Bad Request"))
        assertTrue(ex.message!!.contains("Campo valor invalido"))
    }

    @Test
    fun `deve criar excecao com mensagem simples`() {
        val ex = NXGateException("Erro de conexao")

        assertEquals(0, ex.code)
        assertEquals("SDK Error", ex.title)
        assertEquals("Erro de conexao", ex.description)
        assertEquals("error", ex.status)
    }

    @Test
    fun `deve criar excecao com causa`() {
        val cause = RuntimeException("timeout")
        val ex = NXGateException("Erro na requisicao: timeout", cause)

        assertEquals(0, ex.code)
        assertNotNull(ex.cause)
        assertEquals("timeout", ex.cause?.message)
    }

    @Test
    fun `toString deve retornar a mensagem`() {
        val ex = NXGateException(
            code = 503,
            title = "Service Unavailable",
            description = "Tente novamente",
        )

        assertEquals(ex.message, ex.toString())
    }
}

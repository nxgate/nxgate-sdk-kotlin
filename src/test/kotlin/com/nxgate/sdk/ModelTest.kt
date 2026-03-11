package com.nxgate.sdk

import com.nxgate.sdk.model.*
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ModelTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    // PixGenerateRequest

    @Test
    fun `deve criar PixGenerateRequest com DSL`() {
        val request = pixGenerateRequest {
            valor = 100.50
            nomePagador = "Joao da Silva"
            documentoPagador = "12345678901"
            descricao = "Pedido #123"
            webhook = "https://meusite.com/webhook"
        }

        assertEquals(100.50, request.valor)
        assertEquals("Joao da Silva", request.nomePagador)
        assertEquals("12345678901", request.documentoPagador)
        assertEquals("Pedido #123", request.descricao)
        assertEquals("https://meusite.com/webhook", request.webhook)
        assertNull(request.forcarPagador)
        assertNull(request.splitUsers)
    }

    @Test
    fun `deve criar PixGenerateRequest com split users`() {
        val request = pixGenerateRequest {
            valor = 200.00
            nomePagador = "Maria"
            documentoPagador = "98765432100"
            splitUser("user1", 70.0)
            splitUser("user2", 30.0)
        }

        assertEquals(2, request.splitUsers?.size)
        assertEquals("user1", request.splitUsers!![0].username)
        assertEquals(70.0, request.splitUsers!![0].percentage)
    }

    @Test
    fun `PixGenerateRequest DSL deve falhar sem valor`() {
        assertFailsWith<IllegalArgumentException> {
            pixGenerateRequest {
                nomePagador = "Joao"
                documentoPagador = "123"
            }
        }
    }

    @Test
    fun `PixGenerateRequest DSL deve falhar com valor zero`() {
        assertFailsWith<IllegalArgumentException> {
            pixGenerateRequest {
                valor = 0.0
                nomePagador = "Joao"
                documentoPagador = "123"
            }
        }
    }

    @Test
    fun `PixGenerateRequest DSL deve falhar sem nomePagador`() {
        assertFailsWith<IllegalArgumentException> {
            pixGenerateRequest {
                valor = 100.0
                documentoPagador = "123"
            }
        }
    }

    @Test
    fun `PixGenerateRequest DSL deve falhar sem documentoPagador`() {
        assertFailsWith<IllegalArgumentException> {
            pixGenerateRequest {
                valor = 100.0
                nomePagador = "Joao"
            }
        }
    }

    @Test
    fun `deve serializar PixGenerateRequest corretamente`() {
        val request = pixGenerateRequest {
            valor = 100.00
            nomePagador = "Joao"
            documentoPagador = "12345678901"
        }

        val serialized = json.encodeToString(PixGenerateRequest.serializer(), request)
        assert(serialized.contains("\"valor\""))
        assert(serialized.contains("\"nome_pagador\""))
        assert(serialized.contains("\"documento_pagador\""))
        // Campos nulos nao devem aparecer
        assert(!serialized.contains("\"email_pagador\""))
    }

    // PixWithdrawRequest

    @Test
    fun `deve criar PixWithdrawRequest com DSL`() {
        val request = pixWithdrawRequest {
            valor = 50.00
            chavePix = "12345678901"
            tipoChave = PixKeyType.CPF
            documento = "12345678901"
        }

        assertEquals(50.00, request.valor)
        assertEquals("12345678901", request.chavePix)
        assertEquals("CPF", request.tipoChave)
        assertEquals("12345678901", request.documento)
    }

    @Test
    fun `PixWithdrawRequest DSL deve falhar sem tipoChave`() {
        assertFailsWith<IllegalArgumentException> {
            pixWithdrawRequest {
                valor = 50.00
                chavePix = "12345678901"
            }
        }
    }

    @Test
    fun `PixWithdrawRequest DSL deve falhar sem chavePix`() {
        assertFailsWith<IllegalArgumentException> {
            pixWithdrawRequest {
                valor = 50.00
                tipoChave = PixKeyType.CPF
            }
        }
    }

    // Deserialization

    @Test
    fun `deve deserializar PixGenerateResponse`() {
        val responseJson = """
        {
            "status": "success",
            "message": "QR Code gerado",
            "paymentCode": "00020126580014br.gov.bcb.pix...",
            "idTransaction": "txn-123",
            "paymentCodeBase64": "base64data..."
        }
        """.trimIndent()

        val response = json.decodeFromString(PixGenerateResponse.serializer(), responseJson)
        assertEquals("success", response.status)
        assertEquals("txn-123", response.idTransaction)
    }

    @Test
    fun `deve deserializar PixWithdrawResponse`() {
        val responseJson = """
        {
            "status": "success",
            "message": "Saque realizado",
            "internalreference": "ref-456"
        }
        """.trimIndent()

        val response = json.decodeFromString(PixWithdrawResponse.serializer(), responseJson)
        assertEquals("success", response.status)
        assertEquals("ref-456", response.internalReference)
    }

    @Test
    fun `deve deserializar BalanceResponse`() {
        val responseJson = """
        {
            "balance": 1000.50,
            "blocked": 200.00,
            "available": 800.50
        }
        """.trimIndent()

        val response = json.decodeFromString(BalanceResponse.serializer(), responseJson)
        assertEquals(1000.50, response.balance)
        assertEquals(200.00, response.blocked)
        assertEquals(800.50, response.available)
    }

    @Test
    fun `deve deserializar TransactionResponse`() {
        val responseJson = """
        {
            "idTransaction": "txn-789",
            "status": "paid",
            "amount": 250.00,
            "paidAt": "2024-01-15T10:30:00Z",
            "endToEnd": "E2E789",
            "type": "cash-in",
            "createdAt": "2024-01-15T10:00:00Z",
            "updatedAt": "2024-01-15T10:30:00Z",
            "magic_id": "magic-789",
            "fee": 3.50
        }
        """.trimIndent()

        val response = json.decodeFromString(TransactionResponse.serializer(), responseJson)
        assertEquals("txn-789", response.idTransaction)
        assertEquals("paid", response.status)
        assertEquals(250.00, response.amount)
        assertEquals("E2E789", response.endToEnd)
        assertEquals("cash-in", response.type)
        assertEquals(3.50, response.fee)
    }

    @Test
    fun `deve ignorar campos desconhecidos na desserializacao`() {
        val responseJson = """
        {
            "status": "success",
            "message": "ok",
            "unknown_field": "ignored",
            "another_unknown": 42
        }
        """.trimIndent()

        val response = json.decodeFromString(PixGenerateResponse.serializer(), responseJson)
        assertEquals("success", response.status)
    }

    // PixKeyType

    @Test
    fun `PixKeyType fromValue deve funcionar`() {
        assertEquals(PixKeyType.CPF, PixKeyType.fromValue("CPF"))
        assertEquals(PixKeyType.CNPJ, PixKeyType.fromValue("CNPJ"))
        assertEquals(PixKeyType.PHONE, PixKeyType.fromValue("PHONE"))
        assertEquals(PixKeyType.EMAIL, PixKeyType.fromValue("EMAIL"))
        assertEquals(PixKeyType.RANDOM, PixKeyType.fromValue("RANDOM"))
    }

    @Test
    fun `PixKeyType fromValue deve ser case-insensitive`() {
        assertEquals(PixKeyType.CPF, PixKeyType.fromValue("cpf"))
        assertEquals(PixKeyType.EMAIL, PixKeyType.fromValue("email"))
    }

    @Test
    fun `PixKeyType fromValue deve falhar com valor desconhecido`() {
        assertFailsWith<IllegalArgumentException> {
            PixKeyType.fromValue("INVALID")
        }
    }

    // Data class features

    @Test
    fun `PixGenerateResponse deve suportar copy`() {
        val original = PixGenerateResponse(status = "success", idTransaction = "txn-1")
        val copy = original.copy(status = "error")
        assertEquals("error", copy.status)
        assertEquals("txn-1", copy.idTransaction)
    }

    @Test
    fun `BalanceResponse deve suportar destructuring`() {
        val balance = BalanceResponse(balance = 1000.0, blocked = 200.0, available = 800.0)
        val (bal, blk, avl) = balance
        assertEquals(1000.0, bal)
        assertEquals(200.0, blk)
        assertEquals(800.0, avl)
    }
}
